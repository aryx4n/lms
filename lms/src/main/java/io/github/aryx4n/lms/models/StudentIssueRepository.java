package io.github.aryx4n.lms.models;

import io.github.aryx4n.lms.db.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentIssueRepository {

    /** Get all issues for a specific student ID */
    public List<Issue> findByStudentId(int studentId) throws SQLException {
        List<Issue> issues = new ArrayList<>();
        String sql =
            "SELECT i.id, i.student_id, i.book_id, s.name, b.title, b.author, " +
            "i.issue_date, i.due_date, i.return_date, i.status, i.fine " +
            "FROM issues i " +
            "JOIN students s ON i.student_id = s.id " +
            "JOIN books b ON i.book_id = b.id " +
            "WHERE i.student_id = ? ORDER BY i.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Issue issue = new Issue();
                issue.setId(rs.getInt("id"));
                issue.setStudentId(rs.getInt("student_id"));
                issue.setBookId(rs.getInt("book_id"));
                issue.setStudentName(rs.getString("name"));
                issue.setBookTitle(rs.getString("title"));
                issue.setBookAuthor(rs.getString("author"));
                issue.setIssueDate(rs.getDate("issue_date").toLocalDate());
                issue.setDueDate(rs.getDate("due_date").toLocalDate());
                java.sql.Date returnDate = rs.getDate("return_date");
                issue.setReturnDate(returnDate != null ? returnDate.toLocalDate() : null);
                issue.setStatus(rs.getString("status"));
                issue.setFine(rs.getDouble("fine"));
                issues.add(issue);
            }
        }
        return issues;
    }
}
