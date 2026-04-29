package io.github.aryx4n.lms.models;

import io.github.aryx4n.lms.db.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class IssueRepository {

    private static final double FINE_PER_DAY = 5.0;

    private Issue mapRow(ResultSet rs) throws SQLException {
        Issue issue = new Issue();
        issue.setId(rs.getInt("i.id"));
        issue.setStudentId(rs.getInt("i.student_id"));
        issue.setBookId(rs.getInt("i.book_id"));
        issue.setStudentName(rs.getString("s.name"));
        issue.setBookTitle(rs.getString("b.title"));
        issue.setBookAuthor(rs.getString("b.author"));
        issue.setIssueDate(rs.getDate("i.issue_date").toLocalDate());
        issue.setDueDate(rs.getDate("i.due_date").toLocalDate());
        Date returnDate = rs.getDate("i.return_date");
        issue.setReturnDate(returnDate != null ? returnDate.toLocalDate() : null);
        issue.setStatus(rs.getString("i.status"));
        issue.setFine(rs.getDouble("i.fine"));
        return issue;
    }

    private static final String JOIN_SQL =
        "SELECT i.id, i.student_id, i.book_id, s.name, b.title, b.author, " +
        "i.issue_date, i.due_date, i.return_date, i.status, i.fine " +
        "FROM issues i " +
        "JOIN students s ON i.student_id = s.id " +
        "JOIN books b ON i.book_id = b.id ";

    public List<Issue> findAll() throws SQLException {
        List<Issue> issues = new ArrayList<>();
        String sql = JOIN_SQL + "ORDER BY i.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) issues.add(mapRowAlias(rs));
        }
        return issues;
    }

    /**
     * Filter issues by student name / book title (query) and/or status.
     * status can be: "ISSUED", "RETURNED", "OVERDUE", or "" for all.
     */
    public List<Issue> search(String query, String status) throws SQLException {
        List<Issue> issues = new ArrayList<>();
        StringBuilder sql = new StringBuilder(JOIN_SQL + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append("AND (LOWER(s.name) LIKE ? OR LOWER(b.title) LIKE ?) ");
            String like = "%" + query.toLowerCase() + "%";
            params.add(like); params.add(like);
        }

        if (status != null && !status.isBlank()) {
            if ("OVERDUE".equalsIgnoreCase(status)) {
                sql.append("AND i.status = 'ISSUED' AND i.due_date < CURRENT_DATE ");
            } else {
                sql.append("AND i.status = ? ");
                params.add(status.toUpperCase());
            }
        }

        sql.append("ORDER BY i.id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) issues.add(mapRowAlias(rs));
        }
        return issues;
    }

    public List<Issue> findActive() throws SQLException {
        List<Issue> issues = new ArrayList<>();
        String sql = JOIN_SQL + "WHERE i.status = 'ISSUED' ORDER BY i.due_date";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) issues.add(mapRowAlias(rs));
        }
        return issues;
    }

    public List<Issue> findOverdue() throws SQLException {
        List<Issue> issues = new ArrayList<>();
        String sql = JOIN_SQL + "WHERE i.status = 'ISSUED' AND i.due_date < CURRENT_DATE ORDER BY i.due_date";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) issues.add(mapRowAlias(rs));
        }
        return issues;
    }

    public Issue findById(int id) throws SQLException {
        String sql = JOIN_SQL + "WHERE i.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRowAlias(rs);
        }
        return null;
    }

    private Issue mapRowAlias(ResultSet rs) throws SQLException {
        Issue issue = new Issue();
        issue.setId(rs.getInt("id"));
        issue.setStudentId(rs.getInt("student_id"));
        issue.setBookId(rs.getInt("book_id"));
        issue.setStudentName(rs.getString("name"));
        issue.setBookTitle(rs.getString("title"));
        issue.setBookAuthor(rs.getString("author"));
        issue.setIssueDate(rs.getDate("issue_date").toLocalDate());
        issue.setDueDate(rs.getDate("due_date").toLocalDate());
        Date returnDate = rs.getDate("return_date");
        issue.setReturnDate(returnDate != null ? returnDate.toLocalDate() : null);
        issue.setStatus(rs.getString("status"));
        issue.setFine(rs.getDouble("fine"));
        return issue;
    }

    public void issueBook(int studentId, int bookId, LocalDate issueDate, LocalDate dueDate) throws SQLException {
        // Check stock
        String checkSql = "SELECT available_quantity FROM books WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int available;
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, bookId);
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next() || rs.getInt(1) <= 0) {
                        throw new IllegalStateException("Book is out of stock");
                    }
                    available = rs.getInt(1);
                }

                // Insert issue record
                String insertSql = "INSERT INTO issues (student_id, book_id, issue_date, due_date, status, fine) VALUES (?, ?, ?, ?, 'ISSUED', 0)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, studentId);
                    ps.setInt(2, bookId);
                    ps.setDate(3, Date.valueOf(issueDate));
                    ps.setDate(4, Date.valueOf(dueDate));
                    ps.executeUpdate();
                }

                // Decrease available quantity
                String updateSql = "UPDATE books SET available_quantity = available_quantity - 1 WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public double returnBook(int issueId) throws SQLException {
        Issue issue = findById(issueId);
        if (issue == null) throw new IllegalStateException("Issue record not found");
        if ("RETURNED".equals(issue.getStatus())) throw new IllegalStateException("Book already returned");

        LocalDate returnDate = LocalDate.now();
        double fine = 0;
        if (returnDate.isAfter(issue.getDueDate())) {
            long daysLate = java.time.temporal.ChronoUnit.DAYS.between(issue.getDueDate(), returnDate);
            fine = daysLate * FINE_PER_DAY;
        }

        final double finalFine = fine;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String updateIssueSql = "UPDATE issues SET status='RETURNED', return_date=?, fine=? WHERE id=?";
                try (PreparedStatement ps = conn.prepareStatement(updateIssueSql)) {
                    ps.setDate(1, Date.valueOf(returnDate));
                    ps.setDouble(2, finalFine);
                    ps.setInt(3, issueId);
                    ps.executeUpdate();
                }

                String updateBookSql = "UPDATE books SET available_quantity = available_quantity + 1 WHERE id=?";
                try (PreparedStatement ps = conn.prepareStatement(updateBookSql)) {
                    ps.setInt(1, issue.getBookId());
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
        return finalFine;
    }

    public int countIssued() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM issues WHERE status = 'ISSUED'")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countOverdue() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM issues WHERE status = 'ISSUED' AND due_date < CURRENT_DATE")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
