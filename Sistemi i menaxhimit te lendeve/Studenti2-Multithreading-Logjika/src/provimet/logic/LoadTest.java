package provimet.logic;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import provimet.net.Log;
import provimet.net.Protocol;
import provimet.net.Response;
import provimet.net.ServerConnection;
import provimet.net.TestReport;

/**
 * Testi kryesor i projektit: 30 studentë aplikojnë njëkohësisht për 20 vende.
 * Secili student ka lidhjen e vet TCP dhe thread-in e vet; CyclicBarrier i nis të gjithë bashkë.
 * Përdorimi: LoadTest [ip] [porti] [fjalëkalimi i adminit]
 */
public class LoadTest {

    private static final int STUDENTS = 30;
    private static final int SEATS = 20;
    private static final String TERM = "Testi i ngarkesës";

    public static void main(String[] args) throws Exception {
        Log.useUtf8();
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : Protocol.DEFAULT_PORT;
        String adminPassword = args.length > 2 ? args[2] : "admin123";
        TestReport report = new TestReport();
        List<ServerConnection> students = new ArrayList<>();
        ExecutorService executor = Executors.newFixedThreadPool(STUDENTS);

        try (ServerConnection admin = new ServerConnection(host, port)) {
            must(admin.call("LOGIN", "admin", adminPassword));
            long examId = createExam(admin);
            System.out.println("TESTI KRYESOR: " + STUDENTS + " studentë, " + SEATS + " vende, server "
                    + host + ":" + port + ", provimi #" + examId + "\n");

            for (int i = 1; i <= STUDENTS; i++) {
                ServerConnection connection = new ServerConnection(host, port);
                students.add(connection);
                must(connection.call("LOGIN", String.format("student%02d", i), "student123"));
            }

            Map<String, Integer> first = applyAll(students, executor, "REGISTER", examId);
            System.out.println("Përgjigjet: " + first);
            report.check("U pranuan saktësisht " + SEATS, first.getOrDefault("OK", 0) == SEATS);
            report.check("U refuzuan " + (STUDENTS - SEATS) + " sepse nuk kishte vend",
                    first.getOrDefault("EXAM_FULL", 0) == STUDENTS - SEATS);
            checkDatabase(admin, examId, SEATS, report);

            Map<String, Integer> second = applyAll(students, executor, "REGISTER", examId);
            System.out.println("\nTë gjithë provojnë përsëri: " + second);
            report.check("Asnjë regjistrim i dyfishtë", second.getOrDefault("ALREADY_REGISTERED", 0) == SEATS
                    && second.getOrDefault("OK", 0) == 0);

            Map<String, Integer> cancel = applyAll(students.subList(0, 15), executor, "UNREGISTER", examId);
            int cancelled = cancel.getOrDefault("OK", 0);
            Map<String, Integer> third = applyAll(students, executor, "REGISTER", examId);
            System.out.println("\nU çregjistruan " + cancelled + ", pastaj të gjithë aplikojnë: " + third);
            report.check("Vendet e liruara u plotësuan saktësisht", third.getOrDefault("OK", 0) == cancelled);
            checkDatabase(admin, examId, SEATS, report);

            sameStudentTwice(host, port, admin, report);
        } finally {
            students.forEach(ServerConnection::close);
            executor.shutdown();
        }
        System.exit(report.finish());
    }

    /** I njëjti student dërgon 10 kërkesa paralele: vetëm njëra duhet të pranohet. */
    private static void sameStudentTwice(String host, int port, ServerConnection admin, TestReport report)
            throws Exception {
        long examId = createExam(admin);
        List<ServerConnection> connections = new ArrayList<>();
        ExecutorService executor = Executors.newFixedThreadPool(10);
        try {
            for (int i = 0; i < 10; i++) {
                ServerConnection connection = new ServerConnection(host, port);
                connections.add(connection);
                must(connection.call("LOGIN", "student01", "student123"));
            }
            Map<String, Integer> result = applyAll(connections, executor, "REGISTER", examId);
            System.out.println("\nI njëjti student nga 10 klientë njëkohësisht: " + result);
            report.check("U pranua vetëm një kërkesë", result.getOrDefault("OK", 0) == 1);
            checkDatabase(admin, examId, 1, report);
        } finally {
            connections.forEach(ServerConnection::close);
            executor.shutdown();
        }
    }

    /** Dërgon komandën nga të gjitha lidhjet në të njëjtin çast dhe numëron përgjigjet sipas kodit. */
    private static Map<String, Integer> applyAll(List<ServerConnection> connections, ExecutorService executor,
                                                 String command, long examId) throws Exception {
        CyclicBarrier startLine = new CyclicBarrier(connections.size());
        List<Future<Response>> replies = new ArrayList<>();
        for (ServerConnection connection : connections) {
            replies.add(executor.submit(() -> {
                startLine.await();
                return connection.call(command, examId);
            }));
        }
        Map<String, Integer> codes = new TreeMap<>();
        for (Future<Response> reply : replies) {
            codes.merge(reply.get().code(), 1, Integer::sum);
        }
        return codes;
    }

    private static void checkDatabase(ServerConnection admin, long examId, int expected, TestReport report)
            throws Exception {
        List<List<String>> list = must(admin.call("EXAM_LIST", examId)).rows();
        long unique = new HashSet<>(list.stream().map(row -> row.get(0)).toList()).size();
        report.check("Databaza ka " + expected + " regjistrime, të gjitha nga studentë të ndryshëm",
                list.size() == expected && unique == expected);
    }

    /** Krijon provim të ri pas të gjithë provimeve të afatit të testit, që të mos ketë mbivendosje orari. */
    private static long createExam(ServerConnection admin) throws Exception {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        String termId = null;
        for (List<String> term : must(admin.call("LIST_TERMS")).rows()) {
            if (term.get(1).startsWith(TERM) && term.get(4).equals("HAPUR")) {
                termId = term.get(0);
            }
        }
        if (termId == null) {
            termId = must(admin.call("CREATE_TERM", TERM + " " + now.toString().replace('T', ' '), now.minusDays(1), now.plusDays(90)))
                    .rows().get(0).get(0);
            must(admin.call("OPEN_TERM", termId));
        }
        LocalDateTime start = now.plusDays(100);
        for (List<String> exam : must(admin.call("LIST_EXAMS", termId)).rows()) {
            LocalDateTime next = LocalDateTime.parse(exam.get(6)).plusDays(1);
            start = next.isAfter(start) ? next : start;
        }
        return Long.parseLong(must(admin.call("CREATE_EXAM", termId, "Prova " + STUDENTS + "/" + SEATS,
                "Testues", "Salla e testit", start, 120, SEATS)).rows().get(0).get(0));
    }

    private static Response must(Response response) {
        if (!response.isOk()) {
            throw new IllegalStateException(response.code() + ": " + response.message());
        }
        return response;
    }
}
