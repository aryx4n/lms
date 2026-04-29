package io.github.aryx4n.lms.models;

import io.github.aryx4n.lms.db.DatabaseConnection;

import java.sql.*;

public class AdminRepository {

    /** Verify admin credentials — returns true if username+password match */
    public boolean authenticate(String username, String password) throws SQLException {
        String sql = "SELECT id FROM admins WHERE username = ? AND password = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        }
    }

    public String getAdminName(String username) throws SQLException {
        String sql = "SELECT name FROM admins WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getString("name") : username;
        }
    }
}
