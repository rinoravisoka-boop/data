package provimet.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Ana e klientit: hap lidhjen, dërgon kërkesa dhe pret përgjigjet.
 * Mund të thirret nga shumë thread-e; përgjigjet çiftohen me kërkesat sipas numrit rendor.
 */
public class ServerConnection implements AutoCloseable {

    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int REPLY_TIMEOUT_S = 30;
    private static final int PING_INTERVAL_MS = 15_000;

    private final Socket socket = new Socket();
    private final DataInputStream in;
    private final DataOutputStream out;
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final Map<Integer, CompletableFuture<Response>> pending = new ConcurrentHashMap<>();
    private volatile boolean closed;
    private volatile String closeReason = "Lidhja me serverin u ndërpre";
    private volatile Consumer<String> eventListener = code -> { };
    private volatile Consumer<String> disconnectListener = reason -> { };

    public ServerConnection(String host, int port) throws IOException {
        try {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setTcpNoDelay(true);
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        } catch (IOException e) {
            ExamServer.closeQuietly(socket);
            throw new IOException("Serveri " + host + ":" + port + " nuk u gjet. Kontrollo IP-në, "
                    + "nëse serveri është ndezur dhe firewall-in.", e);
        }
        startDaemon(this::readLoop, "client-reader");
        startDaemon(this::pingLoop, "client-ping");
    }

    private static void startDaemon(Runnable task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    /** Dërgon komandën dhe bllokohet deri te përgjigjja. Mos e thirr nga thread-i i GUI-së. */
    public Response call(String command, Object... args) throws IOException {
        int id = nextId.getAndIncrement();
        CompletableFuture<Response> reply = new CompletableFuture<>();
        pending.put(id, reply);
        try {
            if (closed) {
                throw new IOException(closeReason);
            }
            List<String> texts = java.util.Arrays.stream(args).map(String::valueOf).toList();
            sendRaw(Protocol.encode(new Request(id, command, texts)));
            return reply.get(REPLY_TIMEOUT_S, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new IOException("Serveri nuk u përgjigj me kohë", e);
        } catch (ExecutionException e) {
            throw new IOException(e.getCause().getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Kërkesa u ndërpre", e);
        } finally {
            pending.remove(id);
        }
    }

    /** Dërgon një kornizë të gatshme; testet e përdorin edhe për mesazhe të prishura me qëllim. */
    void sendRaw(byte[] body) throws IOException {
        synchronized (out) {
            Protocol.writeFrame(out, body);
            out.flush();
        }
    }

    private void readLoop() {
        try {
            while (true) {
                Response response = Protocol.decodeResponse(Protocol.readFrame(in, Protocol.MAX_RESPONSE_BYTES));
                if (response.status() == Response.Status.EVENT) {
                    eventListener.accept(response.code());
                } else if (response.id() == 0) {
                    // Gabim i përgjithshëm që nuk i përket një kërkese të caktuar, p.sh. SERVER_BUSY.
                    closeReason = response.message();
                } else {
                    CompletableFuture<Response> reply = pending.remove(response.id());
                    if (reply != null) {
                        reply.complete(response);
                    }
                }
            }
        } catch (IOException e) {
            boolean unexpected = !closed;
            closed = true;
            ExamServer.closeQuietly(socket);
            pending.values().forEach(reply -> reply.completeExceptionally(new IOException(closeReason)));
            if (unexpected) {
                disconnectListener.accept(closeReason);
            }
        }
    }

    private void pingLoop() {
        try {
            while (!closed) {
                Thread.sleep(PING_INTERVAL_MS);
                if (!closed) {
                    call("PING");
                }
            }
        } catch (IOException e) {
            // Lexuesi e lajmëron shkëputjen; mbyllja e zgjon nëse rrjeti ka rënë pa sinjal.
            ExamServer.closeQuietly(socket);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Thirret nga thread-i lexues kur serveri njofton për një ndryshim. */
    public void onEvent(Consumer<String> listener) {
        eventListener = listener;
    }

    public void onDisconnect(Consumer<String> listener) {
        disconnectListener = listener;
    }

    @Override
    public void close() {
        closed = true;
        ExamServer.closeQuietly(socket);
    }
}
