package io.github.aryx4n.lms.models;

import io.github.aryx4n.lms.db.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentRepository {

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getInt("id"));
        s.setName(rs.getString("name"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setDepartment(rs.getString("department"));
        // password column may not exist in old schema — handle gracefully
        try { s.setPassword(rs.getString("password")); } catch (SQLException ignored) {}
        return s;
    }

    public List<Student> findAll() throws SQLException {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT * FROM students ORDER BY name";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) students.add(mapRow(rs));
        }
        return students;
    }

    /** Filter students by name/email/phone and optionally by department. */
    public List<Student> search(String query, String department) throws SQLException {
        List<Student> students = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM students WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(email) LIKE ? OR phone LIKE ?)");
            String like = "%" + query.toLowerCase() + "%";
            params.add(like); params.add(like); params.add("%" + query + "%");
        }
        if (department != null && !department.isBlank()) {
            sql.append(" AND LOWER(department) = LOWER(?)");
            params.add(department);
        }
        sql.append(" ORDER BY name");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) students.add(mapRow(rs));
        }
        return students;
    }

    /** Returns distinct department values for filter dropdown. */
    public List<String> findAllDepartments() throws SQLException {
        List<String> depts = new ArrayList<>();
        String sql = "SELECT DISTINCT department FROM students WHERE department IS NOT NULL AND department <> '' ORDER BY department";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) depts.add(rs.getString("department"));
        }
        return depts;
    }

    public Student findById(int id) throws SQLException {
        String sql = "SELECT * FROM students WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    /** Authenticate student by email + plain-text password */
    public Student findByEmailAndPassword(String email, String password) throws SQLException {
        String sql = "SELECT * FROM students WHERE LOWER(email) = LOWER(?) AND password = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setString(2, password.trim());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    public void create(String name, String email, String phone, String department, String password) throws SQLException {
        String sql = "INSERT INTO students (name, email, phone, department, password) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setString(4, department);
            ps.setString(5, password == null || password.isBlank() ? "student123" : password);
            ps.executeUpdate();
        }
    }

    /** Legacy create without password — uses default */
    public void create(String name, String email, String phone, String department) throws SQLException {
        create(name, email, phone, department, "student123");
    }

    public void update(int id, String name, String email, String phone, String department) throws SQLException {
        String sql = "UPDATE students SET name=?, email=?, phone=?, department=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setString(4, department);
            ps.setInt(5, id);
            ps.executeUpdate();
        }
    }

    public void updatePassword(int id, String newPassword) throws SQLException {
        String sql = "UPDATE students SET password=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public int countTotal() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM students")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Ensure the password column exists — run once at startup */
    public void ensurePasswordColumn() {
        String alter = "ALTER TABLE students ADD COLUMN IF NOT EXISTS password VARCHAR(255) DEFAULT 'student123'";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(alter);
        } catch (Exception e) {
            System.err.println("[WARN] Could not add password column: " + e.getMessage());
        }
    }
}
