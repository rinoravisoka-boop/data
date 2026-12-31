package provimet.db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Komandat SQL për përdoruesit. PreparedStatement kudo, kundër SQL Injection. */
public class UserRepository {

    public record Account(long id, String username, String fullName, String role, String passwordHash) {
    }

    private final Database db;

    public UserRepository(Database db) {
        this.db = db;
    }

    /** Kthen null kur përdoruesi nuk ekziston. */
    public Account findByUsername(String username) throws SQLException {
        return db.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, username, full_name, role, password_hash FROM users WHERE username = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? new Account(rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5)) : null;
                }
            }
        });
    }

    public void insert(String username, String fullName, String indexNo, String role, String passwordHash)
            throws SQLException {
        db.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO users(username, full_name, index_no, role, password_hash) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, username);
                ps.setString(2, fullName);
                ps.setString(3, indexNo);
                ps.setString(4, role);
                ps.setString(5, passwordHash);
                return ps.executeUpdate();
            }
        });
    }

    public void updatePassword(long userId, String passwordHash) throws SQLException {
        db.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
                ps.setString(1, passwordHash);
                ps.setLong(2, userId);
                return ps.executeUpdate();
            }
        });
    }

    /** Kolonat: numri i indeksit, emri, përdoruesi, numri i provimeve të regjistruara. */
    public List<List<String>> students() throws SQLException {
        return db.query(c -> {
            List<List<String>> rows = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT u.index_no, u.full_name, u.username, COUNT(r.id) FROM users u "
                    + "LEFT JOIN registrations r ON r.student_id = u.id WHERE u.role = 'STUDENT' "
                    + "GROUP BY u.id, u.index_no, u.full_name, u.username ORDER BY u.index_no");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(List.of(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                }
            }
            return rows;
        });
    }

    public boolean isEmpty() throws SQLException {
        return db.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 0;
            }
        });
    }
}
