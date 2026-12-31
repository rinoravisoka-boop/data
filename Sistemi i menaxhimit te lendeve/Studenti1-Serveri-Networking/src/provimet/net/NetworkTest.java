package provimet.net;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Testi i Studentit 1: komunikimi me shumë klientë dhe skenari "Gabimi".
 * Përdorimi: NetworkTest [ip] [porti]   (serveri duhet të jetë i ndezur)
 */
public class NetworkTest {

    private static final int CLIENTS = 20;
    private static final int REQUESTS_PER_CLIENT = 50;

    public static void main(String[] args) throws Exception {
        Log.useUtf8();
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : Protocol.DEFAULT_PORT;
        TestReport report = new TestReport();
        System.out.println("TESTI I RRJETIT me serverin " + host + ":" + port + "\n");

        report.check(CLIENTS + " klientë x " + REQUESTS_PER_CLIENT + " kërkesa paralele, pa humbje",
                manyClients(host, port) == CLIENTS * REQUESTS_PER_CLIENT);

        try (ServerConnection client = new ServerConnection(host, port)) {
            report.expect("Komandë e panjohur refuzohet", "UNKNOWN_COMMAND", client.call("FSHIJ_GJITHCKA"));
            report.expect("Veprim pa u kyçur refuzohet", "NOT_LOGGED_IN", client.call("REGISTER", 1));
            report.expect("Numër i gabuar argumentesh refuzohet", "INVALID_DATA", client.call("LOGIN", "vetëm-emri"));
            client.sendRaw(new byte[] {1, 2, 3});
            report.expect("Mesazh i palexueshëm: e njëjta lidhje vazhdon", "OK", client.call("PING"));

            report.expect("Kyçja si student", "OK", client.call("LOGIN", "student01", "student123"));
            report.expect("Studenti nuk mund të hapë afat (i paautorizuar)", "FORBIDDEN",
                    client.call("OPEN_TERM", 1));
        }

        // Bajtë që nuk i përkasin protokollit tonë (p.sh. një shfletues).
        try (Socket socket = new Socket(host, port)) {
            socket.setSoTimeout(5_000);
            socket.getOutputStream().write("GET / HTTP/1.1\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().flush();
            report.check("Protokoll i huaj: serveri e mbyll lidhjen", closesConnection(socket));
        }

        // Shkëputje e papritur: gjysma e një mesazhi dhe pastaj RST.
        for (int i = 0; i < 5; i++) {
            Socket socket = new Socket(host, port);
            socket.getOutputStream().write(new byte[] {0, 0, 0, 50, 1, 2});
            socket.getOutputStream().flush();
            socket.setSoLinger(true, 0);
            socket.close();
        }
        try (ServerConnection client = new ServerConnection(host, port)) {
            report.expect("Pas 5 shkëputjeve të papritura serveri punon", "OK", client.call("PING"));
        }
        System.exit(report.finish());
    }

    private static int manyClients(String host, int port) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(CLIENTS);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < CLIENTS; i++) {
            results.add(executor.submit(() -> {
                int ok = 0;
                try (ServerConnection client = new ServerConnection(host, port)) {
                    for (int r = 0; r < REQUESTS_PER_CLIENT; r++) {
                        if (client.call("PING").isOk()) {
                            ok++;
                        }
                    }
                }
                return ok;
            }));
        }
        int total = 0;
        for (Future<Integer> result : results) {
            total += result.get();
        }
        executor.shutdown();
        return total;
    }

    private static boolean closesConnection(Socket socket) {
        try {
            while (socket.getInputStream().read() != -1) {
                // Lexojmë mesazhin e gabimit deri te fundi i lidhjes.
            }
            return true;
        } catch (java.net.SocketTimeoutException e) {
            return false;
        } catch (IOException e) {
            return true;
        }
    }
}
