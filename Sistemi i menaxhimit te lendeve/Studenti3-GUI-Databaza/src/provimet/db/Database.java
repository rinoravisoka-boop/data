package provimet.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.h2.jdbcx.JdbcConnectionPool;

/** Lidhja me databazën H2: një grup lidhjesh (pool) dhe ekzekutimi i transaksioneve. */
public class Database implements AutoCloseable {

    /** Punë që kryhet brenda një lidhjeje. */
    @FunctionalInterface
    public interface Work<T> {
        T run(Connection connection) throws SQLException;
    }

    private static final int MAX_CONNECTIONS = 20;

    private final JdbcConnectionPool pool;

    /** Hap databazën; nëse skedari nuk ekziston, e krijon bashkë me tabelat. */
    public Database(Path file, String user, String password) throws SQLException {
        this("jdbc:h2:file:" + file.toAbsolutePath().normalize() + ";LOCK_TIMEOUT=10000", user, password);
    }

    private Database(String url, String user, String password) throws SQLException {
        pool = JdbcConnectionPool.create(url, user, password);
        pool.setMaxConnections(MAX_CONNECTIONS);
        try (Connection connection = pool.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute(readSchema());
        } catch (SQLException e) {
            pool.dispose();
            throw e;
        }
    }

    private static String readSchema() {
        try (InputStream in = Database.class.getResourceAsStream("schema.sql")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("schema.sql nuk u lexua", e);
        }
    }

    /** Për leximet: çdo komandë SQL qëndron më vete. */
    public <T> T query(Work<T> work) throws SQLException {
        try (Connection connection = pool.getConnection()) {
            return work.run(connection);
        }
    }

    /** Transaksion atomik: ose ruhen të gjitha ndryshimet (commit), ose asnjë (rollback). */
    public <T> T transaction(Work<T> work) throws SQLException {
        try (Connection connection = pool.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Override
    public void close() {
        pool.dispose();
    }
}
