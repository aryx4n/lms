package io.github.aryx4n.lms.controllers;

import io.github.aryx4n.lms.models.Book;
import io.github.aryx4n.lms.models.BookRepository;
import io.github.dhruvrawatdev.expressify.SimpleHandler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BookController {

    private final BookRepository repo;

    public BookController(BookRepository repo) {
        this.repo = repo;
    }

    public SimpleHandler list() {
        return (req, res) -> {
            try {
                String query = req.query("q", "");
                String category = req.query("category", "");
                List<Book> books = repo.search(query, category);
                List<String> categories = repo.findAllCategories();
                Map<String, Object> model = new HashMap<>();
                model.put("books", books);
                model.put("categories", categories);
                model.put("query", query);
                model.put("selectedCategory", category);
                model.put("activePage", "books");
                String success = req.query("success");
                String error   = req.query("error");
                if (success != null) model.put("success", success);
                if (error   != null) model.put("error",   error);
                res.render("books/list", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler showAddForm() {
        return (req, res) -> {
            Map<String, Object> model = new HashMap<>();
            model.put("book", null);
            model.put("activePage", "books");
            res.render("books/form", model);
        };
    }

    public SimpleHandler create() {
        return (req, res) -> {
            try {
                String title    = req.body("title");
                String author   = req.body("author");
                String category = req.body("category");
                String qtyStr   = req.body("quantity");

                if (title == null || title.isBlank() || author == null || author.isBlank()) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Title and Author are required.");
                    model.put("book", null);
                    model.put("activePage", "books");
                    res.status(400).render("books/form", model);
                    return;
                }

                int qty = 1;
                try { qty = Integer.parseInt(qtyStr); } catch (Exception ignored) {}
                if (qty < 1) qty = 1;

                String cat = category != null && !category.isBlank() ? category.trim() : "General";

                // Check if a duplicate already exists to give a meaningful message
                boolean isUpdate = repo.findExisting(title.trim(), author.trim(), cat) != null;
                repo.create(title.trim(), author.trim(), cat, qty);

                String msg = isUpdate
                    ? qty + "+copies+added+to+existing+stock+for+%22" + java.net.URLEncoder.encode(title.trim(), java.nio.charset.StandardCharsets.UTF_8) + "%22"
                    : "Book+added+successfully";
                res.redirect("/books?success=" + msg);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler showEditForm() {
        return (req, res) -> {
            try {
                int id = Integer.parseInt(req.param("id"));
                Book book = repo.findById(id);
                if (book == null) { res.status(404).send("Book not found"); return; }
                Map<String, Object> model = new HashMap<>();
                model.put("book", book);
                model.put("activePage", "books");
                res.render("books/form", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler update() {
        return (req, res) -> {
            try {
                int id = Integer.parseInt(req.param("id"));
                String title = req.body("title");
                String author = req.body("author");
                String category = req.body("category");
                int qty = 1;
                try { qty = Integer.parseInt(req.body("quantity")); } catch (Exception ignored) {}

                if (title == null || title.isBlank() || author == null || author.isBlank()) {
                    Book book = repo.findById(id);
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Title and Author are required.");
                    model.put("book", book);
                    model.put("activePage", "books");
                    res.status(400).render("books/form", model);
                    return;
                }

                repo.update(id, title.trim(), author.trim(), category != null ? category.trim() : "General", qty);
                res.redirect("/books?success=Book+updated+successfully");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler delete() {
        return (req, res) -> {
            try {
                int id = Integer.parseInt(req.param("id"));
                repo.delete(id);
                res.redirect("/books?success=Book+deleted+successfully");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }
}
