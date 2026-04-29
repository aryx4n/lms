package io.github.aryx4n.lms.controllers;

import io.github.aryx4n.lms.models.AdminRepository;
import io.github.aryx4n.lms.models.Issue;
import io.github.aryx4n.lms.models.StudentIssueRepository;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.SimpleHandler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuthController {

    private final AdminRepository adminRepo;
    private final StudentRepository studentRepo;
    private final StudentIssueRepository studentIssueRepo;

    public AuthController(AdminRepository adminRepo, StudentRepository studentRepo,
                          StudentIssueRepository studentIssueRepo) {
        this.adminRepo = adminRepo;
        this.studentRepo = studentRepo;
        this.studentIssueRepo = studentIssueRepo;
    }

    // ── Admin login ──────────────────────────────────────────────────────────

    public SimpleHandler showAdminLogin() {
        return (req, res) -> {
            // Already logged in? redirect
            Object role = req.session("role");
            if ("admin".equals(role)) { res.redirect("/"); return; }
            Map<String, Object> model = new HashMap<>();
            String error = req.query("error");
            if (error != null) model.put("error", error);
            res.render("auth/admin-login", model);
        };
    }

    public SimpleHandler adminLogin() {
        return (req, res) -> {
            try {
                String username = req.body("username");
                String password = req.body("password");

                if (username == null || password == null) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Username and password are required.");
                    res.status(400).render("auth/admin-login", model);
                    return;
                }

                boolean ok = adminRepo.authenticate(username.trim(), password.trim());
                if (!ok) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Invalid username or password.");
                    res.status(401).render("auth/admin-login", model);
                    return;
                }

                String name = adminRepo.getAdminName(username.trim());
                req.session("role", "admin");
                req.session("username", username.trim());
                req.session("displayName", name);
                res.redirect("/");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    // ── Student login ────────────────────────────────────────────────────────

    public SimpleHandler showStudentLogin() {
        return (req, res) -> {
            Object role = req.session("role");
            if ("student".equals(role)) { res.redirect("/my-issues"); return; }
            Map<String, Object> model = new HashMap<>();
            String error = req.query("error");
            String success = req.query("success");
            if (error != null) model.put("error", error);
            if (success != null) model.put("success", success);
            res.render("auth/student-login", model);
        };
    }

    public SimpleHandler studentLogin() {
        return (req, res) -> {
            try {
                String email = req.body("email");
                String password = req.body("password");

                if (email == null || email.isBlank()) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Email is required.");
                    res.status(400).render("auth/student-login", model);
                    return;
                }
                if (password == null || password.isBlank()) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Password is required.");
                    res.status(400).render("auth/student-login", model);
                    return;
                }

                // Authenticate by email + password
                io.github.aryx4n.lms.models.Student found =
                    studentRepo.findByEmailAndPassword(email.trim(), password.trim());

                if (found == null) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Invalid email or password.");
                    res.status(401).render("auth/student-login", model);
                    return;
                }

                req.session("role", "student");
                req.session("studentId", found.getId());
                req.session("displayName", found.getName());
                res.redirect("/my-issues");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    // ── Student portal — my issues ──────────────────────────────────────────

    public SimpleHandler myIssues() {
        return (req, res) -> {
            try {
                Object studentIdObj = req.session("studentId");
                if (studentIdObj == null) {
                    res.redirect("/auth/student-login");
                    return;
                }
                int studentId = (int) studentIdObj;
                List<Issue> issues = studentIssueRepo.findByStudentId(studentId);

                long activeCount  = issues.stream().filter(i -> "ISSUED".equals(i.getStatus())).count();
                long overdueCount = issues.stream().filter(Issue::isOverdue).count();
                double totalFine  = issues.stream().mapToDouble(Issue::getFine).sum();

                Map<String, Object> model = new HashMap<>();
                model.put("issues", issues);
                model.put("displayName", req.session("displayName"));
                model.put("activeCount", activeCount);
                model.put("overdueCount", overdueCount);
                model.put("totalFine", totalFine);
                model.put("activePage", "my-issues");
                res.render("student/my-issues", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    // ── Logout ───────────────────────────────────────────────────────────────

    public SimpleHandler logout() {
        return (req, res) -> {
            String role = (String) req.session("role");
            req.session().clear();
            if ("student".equals(role)) {
                res.redirect("/auth/student-login?success=Logged+out+successfully");
            } else {
                res.redirect("/auth/login?success=Logged+out+successfully");
            }
        };
    }
}
