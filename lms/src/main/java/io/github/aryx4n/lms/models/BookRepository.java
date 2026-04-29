package io.github.aryx4n.lms.models;

import io.github.aryx4n.lms.db.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookRepository {

    private Book mapRow(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getInt("id"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setCategory(rs.getString("category"));
        book.setTotalQuantity(rs.getInt("total_quantity"));
        book.setAvailableQuantity(rs.getInt("available_quantity"));
        return book;
    }

    public List<Book> findAll() throws SQLException {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY title";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) books.add(mapRow(rs));
        }
        return books;
    }

    public List<Book> search(String query, String category) throws SQLException {
        List<Book> books = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(title) LIKE ? OR LOWER(author) LIKE ?)");
            String like = "%" + query.toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND category = ?");
            params.add(category);
        }
        sql.append(" ORDER BY title");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) books.add(mapRow(rs));
        }
        return books;
    }

    public Book findById(int id) throws SQLException {
        String sql = "SELECT * FROM books WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    /** Returns an existing book that matches title+author+category (case-insensitive), or null. */
    public Book findExisting(String title, String author, String category) throws SQLException {
        String sql = "SELECT * FROM books WHERE LOWER(title) = LOWER(?) AND LOWER(author) = LOWER(?) AND LOWER(category) = LOWER(?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, category);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    /**
     * Upsert: if a book with the same title, author & category already exists,
     * add the new quantity to its stock instead of inserting a duplicate row.
     */
    public void create(String title, String author, String category, int quantity) throws SQLException {
        Book existing = findExisting(title, author, category);
        if (existing != null) {
            // Increment both total and available quantity on the existing record
            String sql = "UPDATE books SET total_quantity = total_quantity + ?, available_quantity = available_quantity + ? WHERE id = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, quantity);
                ps.setInt(2, quantity);
                ps.setInt(3, existing.getId());
                ps.executeUpdate();
            }
        } else {
            String sql = "INSERT INTO books (title, author, category, total_quantity, available_quantity) VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, title);
                ps.setString(2, author);
                ps.setString(3, category);
                ps.setInt(4, quantity);
                ps.setInt(5, quantity);
                ps.executeUpdate();
            }
        }
    }

    public void update(int id, String title, String author, String category, int totalQuantity) throws SQLException {
        // Keep available_quantity consistent: available += (new total - old total)
        Book existing = findById(id);
        int diff = totalQuantity - existing.getTotalQuantity();
        int newAvailable = Math.max(0, existing.getAvailableQuantity() + diff);
        String sql = "UPDATE books SET title=?, author=?, category=?, total_quantity=?, available_quantity=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, category);
            ps.setInt(4, totalQuantity);
            ps.setInt(5, newAvailable);
            ps.setInt(6, id);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<String> findAllCategories() throws SQLException {
        List<String> cats = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM books ORDER BY category";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) cats.add(rs.getString("category"));
        }
        return cats;
    }

    public int countTotal() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COALESCE(SUM(total_quantity),0) FROM books")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countAvailable() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COALESCE(SUM(available_quantity),0) FROM books")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Merges all duplicate book rows (same LOWER(title)+LOWER(author)+LOWER(category))
     * into a single row with combined quantities. Runs at startup to clean pre-existing data.
     */
    public void mergeDuplicates() {
        String findDups =
            "SELECT LOWER(title) AS t, LOWER(author) AS a, LOWER(category) AS c " +
            "FROM books GROUP BY LOWER(title), LOWER(author), LOWER(category) HAVING COUNT(*) > 1";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<String[]> groups = new ArrayList<>();
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(findDups)) {
                    while (rs.next()) {
                        groups.add(new String[]{ rs.getString("t"), rs.getString("a"), rs.getString("c") });
                    }
                }

                for (String[] g : groups) {
                    // Find the keeper (lowest id) and all duplicate ids
                    String findIds =
                        "SELECT id, total_quantity, available_quantity FROM books " +
                        "WHERE LOWER(title)=? AND LOWER(author)=? AND LOWER(category)=? ORDER BY id";
                    int keeperId = -1;
                    int totalQty = 0, availQty = 0;
                    List<Integer> dupeIds = new ArrayList<>();

                    try (PreparedStatement ps = conn.prepareStatement(findIds)) {
                        ps.setString(1, g[0]); ps.setString(2, g[1]); ps.setString(3, g[2]);
                        ResultSet rs = ps.executeQuery();
                        while (rs.next()) {
                            int id = rs.getInt("id");
                            totalQty += rs.getInt("total_quantity");
                            availQty += rs.getInt("available_quantity");
                            if (keeperId == -1) keeperId = id;
                            else dupeIds.add(id);
                        }
                    }

                    // Update keeper with summed quantities
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE books SET total_quantity=?, available_quantity=? WHERE id=?")) {
                        ps.setInt(1, totalQty); ps.setInt(2, availQty); ps.setInt(3, keeperId);
                        ps.executeUpdate();
                    }

                    // Delete duplicates (reassign any issues to keeper first)
                    for (int dupeId : dupeIds) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE issues SET book_id=? WHERE book_id=?")) {
                            ps.setInt(1, keeperId); ps.setInt(2, dupeId);
                            ps.executeUpdate();
                        }
                        try (PreparedStatement ps = conn.prepareStatement(
                                "DELETE FROM books WHERE id=?")) {
                            ps.setInt(1, dupeId);
                            ps.executeUpdate();
                        }
                    }
                }
                conn.commit();
                if (!groups.isEmpty())
                    System.out.println("[LMS] Merged " + groups.size() + " duplicate book group(s).");
            } catch (Exception e) {
                conn.rollback();
                System.err.println("[WARN] mergeDuplicates failed: " + e.getMessage());
            }
        } catch (Exception e) {
            System.err.println("[WARN] mergeDuplicates connection error: " + e.getMessage());
        }
    }
}
