package provimet.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;

/**
 * I shërben një klienti me dy thread-e:
 * lexuesi merr dhe përpunon kërkesat, shkruesi dërgon mesazhet nga një BlockingQueue.
 *
 * Kjo është skema Prodhues/Konsumator. Pa të, një klient i ngadaltë ose i shkëputur
 * do ta bllokonte thread-in e një klienti tjetër gjatë njoftimeve (broadcast).
 */
class ClientHandler implements Runnable {

    /** Klienti dërgon PING çdo 15 s; pas 60 s heshtjeje lidhja konsiderohet e humbur. */
    private static final int READ_TIMEOUT_MS = 60_000;
    private static final int QUEUE_CAPACITY = 2_000;
    private static final int MAX_INVALID_REQUESTS = 10;
    private static final Response END = Response.event("END");

    private final ExamServer server;
    private final Socket socket;
    private final Session session;
    private final RequestHandler handler;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final BlockingQueue<Response> outbox = new ArrayBlockingQueue<>(QUEUE_CAPACITY);

    ClientHandler(ExamServer server, Socket socket, int number, RequestHandler handler) throws IOException {
        this.server = server;
        this.socket = socket;
        this.handler = handler;
        this.session = new Session(number, socket.getInetAddress().getHostAddress());
        socket.setSoTimeout(READ_TIMEOUT_MS);
        socket.setTcpNoDelay(true);
        in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    void start(ExecutorService pool) {
        pool.execute(this);
        pool.execute(this::writeLoop);
    }

    /** Lexuesi: një kërkesë pas tjetrës, derisa klienti të shkëputet. */
    @Override
    public void run() {
        Log.info(session + " u lidh");
        String reason = "u shkëput";
        int invalid = 0;
        try {
            while (true) {
                byte[] body = Protocol.readFrame(in, Protocol.MAX_REQUEST_BYTES);
                server.countRequest();
                try {
                    Request request = Protocol.decodeRequest(body);
                    send(process(request).withId(request.id()));
                } catch (ProtocolException e) {
                    Log.info(session + " dërgoi kërkesë të pavlefshme: " + e.getMessage());
                    send(Response.error("BAD_REQUEST", e.getMessage()));
                    if (++invalid >= MAX_INVALID_REQUESTS) {
                        reason = "u mbyll pas shumë kërkesave të pavlefshme";
                        break;
                    }
                }
            }
        } catch (ProtocolException e) {
            reason = "u mbyll: " + e.getMessage();
            send(Response.error("BAD_REQUEST", e.getMessage()));
        } catch (EOFException e) {
            reason = "u shkëput";
        } catch (SocketTimeoutException e) {
            reason = "u mbyll: nuk u përgjigj për " + READ_TIMEOUT_MS / 1000 + " s";
        } catch (IOException e) {
            reason = "u shkëput papritur (" + e.getMessage() + ")";
        } finally {
            Log.info(session + " " + reason);
            // Shkruesi dërgon ç'ka mbetur dhe mbyll socket-in. Nëse radha është plot, mbyllet menjëherë.
            if (!outbox.offer(END)) {
                disconnect();
            }
            server.clientFinished(this);
        }
    }

    /** Një gabim i papritur në një kërkesë nuk guxon ta ndalë as këtë klient, as serverin. */
    private Response process(Request request) {
        try {
            return handler.handle(session, request);
        } catch (RuntimeException e) {
            Log.error(session + ", komanda " + request.command(), e);
            return Response.error("SERVER_ERROR", "Gabim i brendshëm në server");
        }
    }

    /** Fut mesazhin në radhë pa pritur. Klienti që nuk lexon fare shkëputet. */
    void send(Response response) {
        if (!outbox.offer(response)) {
            Log.info(session + " nuk po lexon mesazhet dhe po shkëputet");
            disconnect();
        }
    }

    /** Shkruesi: i vetmi thread që shkruan në socket. */
    private void writeLoop() {
        try {
            for (Response next = outbox.take(); next != END; next = outbox.take()) {
                Protocol.writeFrame(out, Protocol.encode(next));
                if (outbox.isEmpty()) {
                    out.flush();
                }
            }
            out.flush();
        } catch (IOException e) {
            // Klienti iku; lexuesi e vëren dhe e pastron sesionin.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            disconnect();
        }
    }

    void disconnect() {
        ExamServer.closeQuietly(socket);
    }
}
