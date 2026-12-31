package provimet.app;

import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import provimet.db.DataSeeder;
import provimet.db.Database;
import provimet.net.Log;

/** Krijon databazën e testimit pa e nisur serverin dhe tregon përmbajtjen. Përdorimi: DatabaseTool [skedari] */
public class DatabaseTool {

    public static void main(String[] args) throws SQLException {
        Log.useUtf8();
        Path file = Path.of(args.length > 0 ? args[0] : "data/provimet");
        try (Database db = new Database(file, "provimet", "fshmn2026")) {
            System.out.println(DataSeeder.seedIfEmpty(db)
                    ? "U krijua databaza e testimit: " + file.toAbsolutePath()
                    : "Databaza ekziston: " + file.toAbsolutePath());
            for (String table : new String[] {"users", "terms", "exams", "registrations", "audit_log"}) {
                int rows = db.query(c -> {
                    try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
                        rs.next();
                        return rs.getInt(1);
                    }
                });
                System.out.printf("  %-14s %d rreshta%n", table, rows);
            }
        }
    }
}
