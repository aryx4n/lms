package io.github.aryx4n.lms.controllers;

import io.github.aryx4n.lms.models.BookRepository;
import io.github.aryx4n.lms.models.IssueRepository;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.SimpleHandler;

import java.util.HashMap;
import java.util.Map;

public class DashboardController {

    private final BookRepository bookRepo;
    private final StudentRepository studentRepo;
    private final IssueRepository issueRepo;

    public DashboardController(BookRepository bookRepo, StudentRepository studentRepo, IssueRepository issueRepo) {
        this.bookRepo = bookRepo;
        this.studentRepo = studentRepo;
        this.issueRepo = issueRepo;
    }

    public SimpleHandler index() {
        return (req, res) -> {
            try {
                Map<String, Object> model = new HashMap<>();
                model.put("totalBooks", bookRepo.countTotal());
                model.put("availableBooks", bookRepo.countAvailable());
                model.put("issuedBooks", issueRepo.countIssued());
                model.put("overdueBooks", issueRepo.countOverdue());
                model.put("totalStudents", studentRepo.countTotal());
                model.put("recentIssues", issueRepo.findActive());
                model.put("overdueList", issueRepo.findOverdue());
                model.put("activePage", "dashboard");
                res.render("dashboard", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Internal Server Error: " + e.getMessage());
            }
        };
    }
}
