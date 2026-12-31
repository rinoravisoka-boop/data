package provimet.net;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Serveri TCP. Një thread i vetëm pranon lidhjet (accept), ndërsa çdo klient
 * shërbehet nga thread-et e një ExecutorService. Një Semaphore kufizon numrin e klientëve.
 */
public class ExamServer implements AutoCloseable {

    private final int port;
    private final int maxClients;
    private final RequestHandler handler;
    private final Semaphore clientSlots;
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private final AtomicInteger clientCounter = new AtomicInteger();
    private final AtomicLong requestCounter = new AtomicLong();
    private final AtomicInteger threadCounter = new AtomicInteger();
    private final ExecutorService pool = Executors.newCachedThreadPool(
            task -> new Thread(task, "server-pool-" + threadCounter.incrementAndGet()));

    private volatile boolean running;
    private ServerSocket serverSocket;

    public ExamServer(int port, int maxClients, RequestHandler handler) {
        this.port = port;
        this.maxClients = maxClients;
        this.handler = handler;
        this.clientSlots = new Semaphore(maxClients);
    }

    /** Hap portën dhe nis thread-in që pranon klientët. */
    public void start() throws IOException {
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(port), 100);
        running = true;
        new Thread(this::acceptLoop, "accept-loop").start();
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                if (clientSlots.tryAcquire()) {
                    startClient(socket);
                } else {
                    rejectBusy(socket);
                }
            } catch (IOException e) {
                // Kur serveri ndalet, accept() ndërpritet me përjashtim; ky rast është i pritur.
                if (running) {
                    Log.error("Pranimi i një klienti dështoi", e);
                }
            }
        }
    }

    private void startClient(Socket socket) {
        ClientHandler client = null;
        try {
            client = new ClientHandler(this, socket, clientCounter.incrementAndGet(), handler);
            clients.add(client);
            client.start(pool);
        } catch (IOException | RuntimeException e) {
            Log.error("Klienti nuk u nis", e);
            closeQuietly(socket);
            if (client != null) {
                clients.remove(client);
            }
            clientSlots.release();
        }
    }

    private void rejectBusy(Socket socket) {
        Log.info("U refuzua " + socket.getRemoteSocketAddress() + ": serveri është plot");
        try (socket; DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {
            Protocol.writeFrame(out, Protocol.encode(
                    Response.error("SERVER_BUSY", "Serveri është plot. Provo përsëri pas pak.")));
            out.flush();
        } catch (IOException e) {
            Log.error("Refuzimi i klientit dështoi", e);
        }
    }

    /** Thirret saktësisht një herë nga çdo ClientHandler kur mbaron punën. */
    void clientFinished(ClientHandler client) {
        clients.remove(client);
        clientSlots.release();
    }

    void countRequest() {
        requestCounter.incrementAndGet();
    }

    /** Njofton të gjithë klientët. Nuk bllokohet: mesazhi vetëm futet në radhën e secilit. */
    public void broadcast(String eventCode) {
        Response event = Response.event(eventCode);
        for (ClientHandler client : clients) {
            client.send(event);
        }
    }

    public String status() {
        return "Klientë aktivë: " + clients.size() + "/" + maxClients
                + ", kërkesa të përpunuara: " + requestCounter.get();
    }

    @Override
    public void close() {
        running = false;
        closeQuietly(serverSocket);
        clients.forEach(ClientHandler::disconnect);
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static void closeQuietly(AutoCloseable resource) {
        if (resource != null) {
            try {
                resource.close();
            } catch (Exception ignored) {
                // Lidhja po mbyllet gjithsesi.
            }
        }
    }
}
