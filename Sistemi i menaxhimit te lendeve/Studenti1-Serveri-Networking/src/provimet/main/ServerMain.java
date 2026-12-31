package provimet.main;

import java.io.IOException;
import java.net.BindException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Properties;
import java.util.Scanner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import provimet.app.RequestRouter;
import provimet.db.DataSeeder;
import provimet.db.Database;
import provimet.db.ExamRepository;
import provimet.db.UserRepository;
import provimet.logic.ExamService;
import provimet.net.ExamServer;
import provimet.net.Log;
import provimet.net.Protocol;

/** Nis serverin: konfigurimi, databaza, logjika dhe rrjeti. Përdorimi: ServerMain [server.properties] */
public class ServerMain {

    public static void main(String[] args) {
        Log.useUtf8();
        try {
            run(args.length > 0 ? Path.of(args[0]) : defaultConfig());
        } catch (BindException e) {
            System.err.println("Porti është i zënë. Ndoshta serveri është i ndezur tashmë.");
            System.exit(1);
        } catch (SQLException e) {
            System.err.println("Databaza nuk u hap. A është e hapur në një program tjetër?\n" + e.getMessage());
            System.exit(1);
        } catch (IOException | NumberFormatException e) {
            System.err.println("Serveri nuk u nis: " + e.getMessage());
            System.exit(1);
        }
    }

    /** Eclipse dhe VS Code e nisin programin nga folderi i projektit, jo nga folderi i Studentit 1. */
    private static Path defaultConfig() {
        Path inProject = Path.of("Studenti1-Serveri-Networking", "server.properties");
        return Files.exists(inProject) ? inProject : Path.of("server.properties");
    }

    private static void run(Path configFile) throws IOException, SQLException {
        Properties config = new Properties();
        if (Files.exists(configFile)) {
            try (var reader = Files.newBufferedReader(configFile)) {
                config.load(reader);
            }
        }
        int port = Integer.parseInt(config.getProperty("port", String.valueOf(Protocol.DEFAULT_PORT)).trim());
        int maxClients = Integer.parseInt(config.getProperty("max.clients", "100").trim());

        // Databaza qëndron pranë server.properties, pavarësisht nga cili folder niset serveri.
        Path dbFile = configFile.toAbsolutePath().resolveSibling(config.getProperty("db.file", "data/provimet").trim());
        Database db = new Database(dbFile,
                config.getProperty("db.user", "provimet").trim(), config.getProperty("db.password", "fshmn2026").trim());
        if (DataSeeder.seedIfEmpty(db)) {
            Log.info("U krijua databaza me të dhëna testimi");
        }
        ExamRepository repository = new ExamRepository(db);
        ExamService service = new ExamService(repository);
        RequestRouter router = new RequestRouter(service, repository, new UserRepository(db));
        ExamServer server = new ExamServer(port, maxClients, router);
        router.setEventPublisher(server::broadcast);
        router.setStatusSupplier(server::status);
        server.start();

        ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
                task -> new Thread(task, "afatet-timer"));
        timer.scheduleWithFixedDelay(() -> closeExpired(service, server), 0, 30, TimeUnit.SECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            timer.shutdownNow();
            server.close();
            db.close();
        }, "shutdown"));

        printAddresses(port);
        readConsole(server);
    }

    private static void closeExpired(ExamService service, ExamServer server) {
        try {
            if (service.closeExpiredTerms()) {
                Log.info("U mbyll automatikisht një afat i skaduar");
                server.broadcast("CHANGED");
            }
        } catch (SQLException | RuntimeException e) {
            // Një përjashtim i pakapur do ta ndalte timer-in përgjithmonë.
            Log.error("Mbyllja automatike e afateve", e);
        }
    }

    private static void printAddresses(int port) throws IOException {
        System.out.println("\n==============================================");
        System.out.println(" SERVERI ËSHTË I NDEZUR, porti " + port);
        System.out.println(" Klientët në laptopët tjerë lidhen me:");
        for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!network.isUp() || network.isLoopback()) {
                continue;
            }
            for (InetAddress address : Collections.list(network.getInetAddresses())) {
                if (address instanceof Inet4Address) {
                    System.out.println("   " + address.getHostAddress() + "   (" + network.getDisplayName() + ")");
                }
            }
        }
        System.out.println(" Në këtë laptop: localhost");
        System.out.println(" Komandat: status, stop");
        System.out.println("==============================================\n");
    }

    private static void readConsole(ExamServer server) {
        Scanner console = new Scanner(System.in);
        while (console.hasNextLine()) {
            switch (console.nextLine().trim().toLowerCase()) {
                case "status" -> System.out.println(server.status());
                case "stop" -> System.exit(0);
                case "" -> { }
                default -> System.out.println("Komandat: status, stop");
            }
        }
    }
}
