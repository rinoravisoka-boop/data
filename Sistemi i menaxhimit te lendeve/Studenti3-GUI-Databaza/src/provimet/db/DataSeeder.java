package provimet.db;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Mbush një databazë bosh me të dhëna testimi. Datat llogariten nga dita e parë e nisjes. */
public final class DataSeeder {

    public static final int STUDENTS = 40;

    private DataSeeder() {
    }

    /** @return true nëse databaza ishte bosh dhe u mbush */
    public static boolean seedIfEmpty(Database db) throws SQLException {
        UserRepository users = new UserRepository(db);
        if (!users.isEmpty()) {
            return false;
        }
        // Studentët e testit kanë të njëjtin fjalëkalim, prandaj mjafton një hash.
        String studentHash = PasswordHasher.hash("student123");
        for (int i = 1; i <= STUDENTS; i++) {
            String number = String.format("%02d", i);
            users.insert("student" + number, "Studenti Test " + number, "2026-" + String.format("%04d", i),
                    "STUDENT", studentHash);
        }

        ExamRepository exams = new ExamRepository(db);
        LocalDate today = LocalDate.now();
        LocalDateTime open = today.minusDays(1).atTime(8, 0);
        LocalDateTime close = today.plusDays(30).atTime(23, 59);
        long current = exams.insertTerm("Afati i rregullt (demo)", open, close, "sistemi");
        exams.setTermStatus(exams.findTerm(current), Term.OPEN, "sistemi");
        LocalDate week = today.plusDays(35);
        exam(exams, current, "Sistemet e shpërndara", "Profesori 1", "Salla 101", week.atTime(9, 0), 20);
        exam(exams, current, "Programimi në Java", "Profesori 2", "Salla 102", week.atTime(10, 0), 25);
        exam(exams, current, "Bazat e të dhënave", "Profesori 3", "Laboratori 1", week.plusDays(1).atTime(9, 0), 15);
        exam(exams, current, "Algoritmet dhe strukturat e të dhënave", "Profesori 1", "Salla 101",
                week.plusDays(2).atTime(11, 0), 30);
        exam(exams, current, "Rrjetat kompjuterike", "Profesori 4", "Laboratori 2", week.plusDays(3).atTime(9, 0), 2);

        long planned = exams.insertTerm("Afati i ardhshëm (demo)", today.plusDays(60).atTime(8, 0),
                today.plusDays(75).atTime(23, 59), "sistemi");
        exam(exams, planned, "Matematika diskrete", "Profesori 5", "Salla 103",
                today.plusDays(80).atTime(9, 0), 40);

        users.insert("admin", "Administrata FSHMN", null, "ADMIN", PasswordHasher.hash("admin123"));
        return true;
    }

    private static void exam(ExamRepository exams, long termId, String subject, String professor, String room,
                             LocalDateTime start, int capacity) throws SQLException {
        exams.insertExam(new Exam(0, termId, subject, professor, room, start, start.plusHours(2), capacity, 0),
                "sistemi");
    }
}
