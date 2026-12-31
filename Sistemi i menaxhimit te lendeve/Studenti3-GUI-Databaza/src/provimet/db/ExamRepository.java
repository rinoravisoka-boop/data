package provimet.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Komandat SQL për afatet, provimet, regjistrimet dhe auditimin.
 * Çdo veprim që prek më shumë se një tabelë kryhet në një transaksion të vetëm.
 */
public class ExamRepository {

    private static final String EXAM_COLUMNS =
            "id, term_id, subject, professor, room, start_time, end_time, capacity, registered";

    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private final Database db;

    public ExamRepository(Database db) {
        this.db = db;
    }

    // ---------- Afatet ----------

    public List<Term> terms() throws SQLException {
        return select("SELECT id, name, reg_open, reg_close, status FROM terms ORDER BY reg_open, id",
                ExamRepository::term);
    }

    public Term findTerm(long id) throws SQLException {
        return first(select("SELECT id, name, reg_open, reg_close, status FROM terms WHERE id = ?",
                ExamRepository::term, id));
    }

    public long insertTerm(String name, LocalDateTime open, LocalDateTime close, String user) throws SQLException {
        return db.transaction(c -> {
            long id = insert(c, "INSERT INTO terms(name, reg_open, reg_close, status) VALUES (?, ?, ?, ?)",
                    name, open, close, Term.PLANNED);
            audit(c, user, "KRIJIM_AFATI", name);
            return id;
        });
    }

    public void updateTerm(long id, String name, LocalDateTime open, LocalDateTime close, String user)
            throws SQLException {
        db.transaction(c -> {
            update(c, "UPDATE terms SET name = ?, reg_open = ?, reg_close = ? WHERE id = ?", name, open, close, id);
            audit(c, user, "NDRYSHIM_AFATI", name);
            return null;
        });
    }

    public void setTermStatus(Term term, String status, String user) throws SQLException {
        db.transaction(c -> {
            update(c, "UPDATE terms SET status = ? WHERE id = ?", status, term.id());
            audit(c, user, "AFATI_" + status, term.name());
            return null;
        });
    }

    // ---------- Provimet ----------

    public List<Exam> examsOfTerm(long termId) throws SQLException {
        return select("SELECT " + EXAM_COLUMNS + " FROM exams WHERE term_id = ? ORDER BY start_time, id",
                ExamRepository::exam, termId);
    }

    public Exam findExam(long id) throws SQLException {
        return first(select("SELECT " + EXAM_COLUMNS + " FROM exams WHERE id = ?", ExamRepository::exam, id));
    }

    public long insertExam(Exam e, String user) throws SQLException {
        return db.transaction(c -> {
            long id = insert(c, "INSERT INTO exams(term_id, subject, professor, room, start_time, end_time, capacity) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    e.termId(), e.subject(), e.professor(), e.room(), e.start(), e.end(), e.capacity());
            audit(c, user, "KRIJIM_PROVIMI", e.subject() + ", vende: " + e.capacity());
            return id;
        });
    }

    public void updateExam(Exam e, String user) throws SQLException {
        db.transaction(c -> {
            update(c, "UPDATE exams SET subject = ?, professor = ?, room = ?, start_time = ?, end_time = ?, "
                    + "capacity = ? WHERE id = ?",
                    e.subject(), e.professor(), e.room(), e.start(), e.end(), e.capacity(), e.id());
            audit(c, user, "NDRYSHIM_PROVIMI", e.subject() + ", vende: " + e.capacity());
            return null;
        });
    }

    public void deleteExam(Exam e, String user) throws SQLException {
        db.transaction(c -> {
            update(c, "DELETE FROM exams WHERE id = ?", e.id());
            audit(c, user, "FSHIRJE_PROVIMI", e.subject());
            return null;
        });
    }

    /** Provimi që e zë të njëjtën sallë në të njëjtën kohë, ose null. */
    public Exam findRoomConflict(Exam e) throws SQLException {
        return first(select("SELECT " + EXAM_COLUMNS + " FROM exams WHERE id <> ? AND LOWER(room) = LOWER(?) "
                + "AND start_time < ? AND end_time > ?", ExamRepository::exam, e.id(), e.room(), e.end(), e.start()));
    }

    // ---------- Regjistrimet ----------

    public boolean isRegistered(long studentId, long examId) throws SQLException {
        return !select("SELECT id FROM registrations WHERE student_id = ? AND exam_id = ?",
                rs -> rs.getLong(1), studentId, examId).isEmpty();
    }

    /** Provim tjetër i studentit që mbivendoset në kohë, ose null. */
    public Exam findStudentConflict(long studentId, Exam e) throws SQLException {
        return first(select("SELECT " + EXAM_COLUMNS + " FROM exams WHERE id <> ? AND start_time < ? AND end_time > ? "
                + "AND id IN (SELECT exam_id FROM registrations WHERE student_id = ?)",
                ExamRepository::exam, e.id(), e.end(), e.start(), studentId));
    }

    /**
     * Regjistrimi atomik. UPDATE-i me kushtin "registered < capacity" është kontrolli i dytë i vendeve,
     * pas Semaphore-it. Nëse ndonjë hap dështon, rollback i kthen të gjithë.
     *
     * @return false kur nuk ka vend të lirë
     */
    public boolean insertRegistration(long studentId, Exam exam, String user) throws SQLException {
        return db.transaction(c -> {
            int taken = update(c, "UPDATE exams SET registered = registered + 1 "
                    + "WHERE id = ? AND registered < capacity", exam.id());
            if (taken == 0) {
                return false;
            }
            insert(c, "INSERT INTO registrations(exam_id, student_id, registered_at) VALUES (?, ?, ?)",
                    exam.id(), studentId, LocalDateTime.now());
            audit(c, user, "REGJISTRIM", exam.subject());
            return true;
        });
    }

    /** @return false kur studenti nuk ishte i regjistruar */
    public boolean deleteRegistration(long studentId, Exam exam, String user) throws SQLException {
        return db.transaction(c -> {
            int deleted = update(c, "DELETE FROM registrations WHERE exam_id = ? AND student_id = ?",
                    exam.id(), studentId);
            if (deleted == 0) {
                return false;
            }
            update(c, "UPDATE exams SET registered = registered - 1 WHERE id = ?", exam.id());
            audit(c, user, "ÇREGJISTRIM", exam.subject());
            return true;
        });
    }

    /** ID-të e provimeve ku është i regjistruar studenti. */
    public List<Long> registeredExamIds(long studentId) throws SQLException {
        return select("SELECT exam_id FROM registrations WHERE student_id = ?", rs -> rs.getLong(1), studentId);
    }

    /** Kolonat: numri i indeksit, emri, koha e regjistrimit. */
    public List<List<String>> studentsOfExam(long examId) throws SQLException {
        return select("SELECT u.index_no, u.full_name, r.registered_at FROM registrations r "
                + "JOIN users u ON u.id = r.student_id WHERE r.exam_id = ? ORDER BY u.full_name, u.index_no",
                rs -> List.of(rs.getString(1), rs.getString(2),
                        rs.getObject(3, LocalDateTime.class).withNano(0).toString()), examId);
    }

    // ---------- Auditimi ----------

    public void audit(String user, String action, String details) throws SQLException {
        db.query(c -> {
            audit(c, user, action, details);
            return null;
        });
    }

    /** 500 veprimet e fundit: koha, përdoruesi, veprimi, detajet. */
    public List<List<String>> auditLog() throws SQLException {
        return select("SELECT created_at, username, action, details FROM audit_log ORDER BY id DESC LIMIT 500",
                rs -> List.of(rs.getObject(1, LocalDateTime.class).withNano(0).toString(),
                        rs.getString(2), rs.getString(3), rs.getString(4)));
    }

    private static void audit(Connection c, String user, String action, String details) throws SQLException {
        insert(c, "INSERT INTO audit_log(created_at, username, action, details) VALUES (?, ?, ?, ?)",
                LocalDateTime.now(), user, action, details);
    }

    // ---------- Ndihmësit JDBC ----------

    private static Term term(ResultSet rs) throws SQLException {
        return new Term(rs.getLong(1), rs.getString(2), rs.getObject(3, LocalDateTime.class),
                rs.getObject(4, LocalDateTime.class), rs.getString(5));
    }

    private static Exam exam(ResultSet rs) throws SQLException {
        return new Exam(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5),
                rs.getObject(6, LocalDateTime.class), rs.getObject(7, LocalDateTime.class),
                rs.getInt(8), rs.getInt(9));
    }

    private <T> List<T> select(String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        return db.query(c -> {
            try (PreparedStatement ps = prepare(c, sql, Statement.NO_GENERATED_KEYS, params);
                 ResultSet rs = ps.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapper.map(rs));
                }
                return result;
            }
        });
    }

    private static int update(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = prepare(c, sql, Statement.NO_GENERATED_KEYS, params)) {
            return ps.executeUpdate();
        }
    }

    private static long insert(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = prepare(c, sql, Statement.RETURN_GENERATED_KEYS, params)) {
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static PreparedStatement prepare(Connection c, String sql, int keys, Object... params)
            throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql, keys);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
        return ps;
    }

    private static <T> T first(List<T> list) {
        return list.isEmpty() ? null : list.get(0);
    }
}
