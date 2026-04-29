package io.github.aryx4n.lms.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    // ── Configure these to match your local PostgreSQL setup ──────────────
    private static final String URL = "jdbc:postgresql://localhost:5432/lms_db";
    private static final String USERNAME = "postgres";
    private static final String PASSWORD = "AryanGurav";
    // ─────────────────────────────────────────────────────────────────────

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("PostgreSQL JDBC driver not found", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }
}
