package io.github.aryx4n.lms.controllers;

import io.github.aryx4n.lms.models.*;
import io.github.dhruvrawatdev.expressify.SimpleHandler;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IssueController {

    private final IssueRepository issueRepo;
    private final BookRepository bookRepo;
    private final StudentRepository studentRepo;

    public IssueController(IssueRepository issueRepo, BookRepository bookRepo, StudentRepository studentRepo) {
        this.issueRepo = issueRepo;
        this.bookRepo = bookRepo;
        this.studentRepo = studentRepo;
    }

    public SimpleHandler list() {
        return (req, res) -> {
            try {
                String query  = req.query("q", "");
                String status = req.query("status", "");

                List<Issue> issues = issueRepo.search(query, status);

                Map<String, Object> model = new HashMap<>();
                model.put("issues",    issues);
                model.put("query",     query);
                model.put("status",    status);
                model.put("activePage", "issues");

                String success = req.query("success");
                String error   = req.query("error");
                if (success != null) model.put("success", success);
                if (error   != null) model.put("error",   error);

                res.render("issues/list", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler showIssueForm() {
        return (req, res) -> {
            try {
                List<Student> students = studentRepo.findAll();
                List<Book> books = bookRepo.findAll();
                Map<String, Object> model = new HashMap<>();
                model.put("students", students);
                model.put("books", books);
                model.put("today", LocalDate.now().toString());
                model.put("defaultDue", LocalDate.now().plusDays(14).toString());
                model.put("activePage", "issues");
                res.render("issues/issue-form", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler issueBook() {
        return (req, res) -> {
            try {
                int studentId = Integer.parseInt(req.body("studentId"));
                int bookId = Integer.parseInt(req.body("bookId"));
                LocalDate issueDate = LocalDate.parse(req.body("issueDate"));
                LocalDate dueDate = LocalDate.parse(req.body("dueDate"));

                issueRepo.issueBook(studentId, bookId, issueDate, dueDate);
                res.redirect("/issues?success=Book+issued+successfully");
            } catch (IllegalStateException e) {
                // Out of stock or validation error
                try {
                    List<Student> students = studentRepo.findAll();
                    List<Book> books = bookRepo.findAll();
                    Map<String, Object> model = new HashMap<>();
                    model.put("students", students);
                    model.put("books", books);
                    model.put("today", LocalDate.now().toString());
                    model.put("defaultDue", LocalDate.now().plusDays(14).toString());
                    model.put("error", e.getMessage());
                    model.put("activePage", "issues");
                    res.status(400).render("issues/issue-form", model);
                } catch (Exception ex) {
                    res.status(500).send("Error: " + ex.getMessage());
                }
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler returnBook() {
        return (req, res) -> {
            try {
                int issueId = Integer.parseInt(req.param("id"));
                double fine = issueRepo.returnBook(issueId);
                String msg = fine > 0
                    ? "Book+returned+successfully.+Fine+collected:+Rs+" + String.format("%.2f", fine)
                    : "Book+returned+successfully.+No+fine.";
                res.redirect("/issues?success=" + msg);
            } catch (IllegalStateException e) {
                res.redirect("/issues?error=" + e.getMessage().replace(" ", "+"));
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }
}
