package provimet.app;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import provimet.net.Log;
import provimet.net.Protocol;
import provimet.net.Response;
import provimet.net.ServerConnection;
import provimet.net.TestReport;

/**
 * Testi i Studentit 3: skenari "Normal" nga hapja e afatit te lista përfundimtare,
 * si dhe validimi, rolet dhe rregullat. Përdorimi: FunctionalTest [ip] [porti] [fjalëkalimi i adminit]
 */
public class FunctionalTest {

    public static void main(String[] args) throws Exception {
        Log.useUtf8();
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : Protocol.DEFAULT_PORT;
        String adminPassword = args.length > 2 ? args[2] : "admin123";
        TestReport t = new TestReport();
        System.out.println("TESTI FUNKSIONAL me serverin " + host + ":" + port + "\n");

        try (ServerConnection admin = new ServerConnection(host, port);
             ServerConnection s1 = new ServerConnection(host, port);
             ServerConnection s2 = new ServerConnection(host, port)) {
            System.out.println("Kyçja dhe rolet");
            t.expect("Fjalëkalim i gabuar", "LOGIN_FAILED", s1.call("LOGIN", "student31", "gabim"));
            t.expect("SQL Injection në kyçje", "LOGIN_FAILED", s1.call("LOGIN", "admin' OR '1'='1", "x"));
            t.expect("Admini kyçet", "OK", admin.call("LOGIN", "admin", adminPassword));
            t.expect("Studenti 31 kyçet", "OK", s1.call("LOGIN", "student31", "student123"));
            t.expect("Studenti 32 kyçet", "OK", s2.call("LOGIN", "student32", "student123"));
            t.expect("Studenti nuk i sheh raportet", "FORBIDDEN", s1.call("TERM_REPORT", 1));
            t.expect("Admini nuk regjistrohet në provim", "FORBIDDEN", admin.call("REGISTER", 1));

            System.out.println("\nKrijimi i afatit dhe orarit");
            LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
            String name = "Testi funksional " + LocalDateTime.now();
            LocalDateTime day = freeDay(admin, now);
            String room = "Salla T" + System.currentTimeMillis() % 1_000_000;
            t.expect("Mbyllja para hapjes refuzohet", "INVALID_DATA",
                    admin.call("CREATE_TERM", name, now, now.minusDays(1)));
            Response term = admin.call("CREATE_TERM", name, now.minusDays(1), now.plusDays(7));
            t.expect("Krijohet afati", "OK", term);
            String termId = id(term);
            Response exam = admin.call("CREATE_EXAM", termId, "Lënda A", "Prof", room, day, 120, 1);
            t.expect("Krijohet provimi me 1 vend", "OK", exam);
            String examA = id(exam);
            t.expect("Salla e zënë refuzohet", "ROOM_CONFLICT",
                    admin.call("CREATE_EXAM", termId, "Lënda B", "Prof", room, day.plusHours(1), 120, 5));
            String examB = id(admin.call("CREATE_EXAM", termId, "Lënda B", "Prof", room + "b", day.plusHours(1), 120, 5));
            t.expect("Kapaciteti 0 refuzohet", "INVALID_DATA",
                    admin.call("CREATE_EXAM", termId, "Lënda C", "Prof", room, day.plusDays(1), 120, 0));

            System.out.println("\nRegjistrimi dhe çregjistrimi");
            t.expect("Para hapjes nuk regjistrohet", "TERM_CLOSED", s1.call("REGISTER", examA));
            t.expect("Afati hapet", "OK", admin.call("OPEN_TERM", termId));
            t.expect("Studenti 31 regjistrohet", "OK", s1.call("REGISTER", examA));
            t.expect("Regjistrimi i dyfishtë refuzohet", "ALREADY_REGISTERED", s1.call("REGISTER", examA));
            t.expect("Provimi i plotë refuzon studentin 32", "EXAM_FULL", s2.call("REGISTER", examA));
            t.expect("Mbivendosja e orarit refuzohet", "TIME_CONFLICT", s1.call("REGISTER", examB));
            t.expect("Çregjistrimi", "OK", s1.call("UNREGISTER", examA));
            t.expect("Çregjistrimi i dytë refuzohet", "NOT_REGISTERED", s1.call("UNREGISTER", examA));
            t.expect("Vendi i liruar merret nga studenti 32", "OK", s2.call("REGISTER", examA));

            System.out.println("\nKapaciteti i konfigurueshëm");
            t.expect("Kapaciteti rritet në 2", "OK",
                    admin.call("UPDATE_EXAM", examA, "Lënda A", "Prof", room, day, 120, 2));
            t.expect("Tani hyn edhe studenti 31", "OK", s1.call("REGISTER", examA));
            t.expect("Kapaciteti nuk bie nën numrin e të regjistruarve", "INVALID_DATA",
                    admin.call("UPDATE_EXAM", examA, "Lënda A", "Prof", room, day, 120, 1));
            t.expect("Provimi me studentë nuk fshihet", "INVALID_STATE", admin.call("DELETE_EXAM", examA));

            System.out.println("\nLista përfundimtare dhe raporti");
            t.expect("Afati mbyllet", "OK", admin.call("CLOSE_TERM", termId));
            t.expect("Pas mbylljes nuk çregjistrohet", "TERM_CLOSED", s1.call("UNREGISTER", examA));
            Response list = admin.call("EXAM_LIST", examA);
            t.check("Lista përfundimtare ka 2 studentë",
                    list.message().startsWith("LISTA PËRFUNDIMTARE") && list.rows().size() == 2);
            Response report = admin.call("TERM_REPORT", termId);
            List<String> first = report.rows().get(0);
            t.check("Raporti: 2 nga 2 vende, 100%",
                    first.get(4).equals("2") && first.get(5).equals("2") && first.get(7).equals("100%"));
        }
        System.exit(t.finish());
    }

    /** Ditë pas të gjitha testeve të mëparshme, që orari i studentëve të mos përplaset me to. */
    private static LocalDateTime freeDay(ServerConnection admin, LocalDateTime now) throws Exception {
        LocalDateTime day = now.plusDays(400);
        for (List<String> exam : admin.call("LIST_EXAMS", 0).rows()) {
            LocalDateTime next = LocalDateTime.parse(exam.get(6)).plusDays(2);
            day = next.isAfter(day) ? next : day;
        }
        return day;
    }

    private static String id(Response response) {
        if (!response.isOk()) {
            throw new IllegalStateException(response.code() + ": " + response.message());
        }
        return response.rows().get(0).get(0);
    }
}
