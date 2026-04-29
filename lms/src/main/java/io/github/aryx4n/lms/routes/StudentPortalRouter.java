package io.github.aryx4n.lms.routes;

import io.github.aryx4n.lms.middlewares.AuthMiddleware;
import io.github.aryx4n.lms.models.*;
import io.github.dhruvrawatdev.expressify.Router;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentPortalRouter {

    public static Router create(StudentIssueRepository studentIssueRepo,
                                BookRepository bookRepo,
                                IssueRepository issueRepo) {
        Router router = new Router();

        // Require student session for all routes
        router.use(AuthMiddleware.requireStudent());

        // ── GET /my-issues — My borrowed books ──────────────────────────
        router.get("/", (req, res) -> {
            try {
                Object studentIdObj = req.session("studentId");
                if (studentIdObj == null) { res.redirect("/"); return; }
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

                // Flash messages via query param
                String success = req.query("success");
                String error   = req.query("error");
                if (success != null) model.put("success", success);
                if (error   != null) model.put("error",   error);

                res.render("student/my-issues", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        });

        // ── GET /my-issues/browse — Browse available books ──────────────
        router.get("/browse", (req, res) -> {
            try {
                String query    = req.query("q");
                String category = req.query("category");

                List<Book> books      = bookRepo.search(query, category);
                List<String> cats     = bookRepo.findAllCategories();

                Map<String, Object> model = new HashMap<>();
                model.put("books", books);
                model.put("categories", cats);
                model.put("query", query != null ? query : "");
                model.put("selectedCategory", category != null ? category : "");
                model.put("displayName", req.session("displayName"));
                model.put("activePage", "browse");

                String success = req.query("success");
                String error   = req.query("error");
                if (success != null) model.put("success", success);
                if (error   != null) model.put("error",   error);

                res.render("student/browse", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        });

        // ── POST /my-issues/request — Student requests to borrow a book ─
        router.post("/request", (req, res) -> {
            try {
                Object studentIdObj = req.session("studentId");
                if (studentIdObj == null) { res.redirect("/auth/student-login"); return; }
                int studentId = (int) studentIdObj;

                String bookIdStr = req.body("bookId");
                if (bookIdStr == null || bookIdStr.isBlank()) {
                    res.redirect("/my-issues/browse?error=Please+select+a+book");
                    return;
                }

                int bookId = Integer.parseInt(bookIdStr.trim());
                Book book  = bookRepo.findById(bookId);

                if (book == null) {
                    res.redirect("/my-issues/browse?error=Book+not+found");
                    return;
                }
                if (book.getAvailableQuantity() <= 0) {
                    res.redirect("/my-issues/browse?error=Book+is+out+of+stock");
                    return;
                }

                // Check student already has this book issued
                List<Issue> studentIssues = studentIssueRepo.findByStudentId(studentId);
                boolean alreadyHas = studentIssues.stream()
                    .anyMatch(i -> i.getBookId() == bookId && "ISSUED".equals(i.getStatus()));
                if (alreadyHas) {
                    res.redirect("/my-issues/browse?error=You+already+have+this+book+issued");
                    return;
                }

                LocalDate today  = LocalDate.now();
                LocalDate dueDate = today.plusDays(14);
                issueRepo.issueBook(studentId, bookId, today, dueDate);

                res.redirect("/my-issues?success=Book+issued+successfully!+Due+date:+" + dueDate);
            } catch (Exception e) {
                e.printStackTrace();
                res.redirect("/my-issues/browse?error=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8));
            }
        });

        return router;
    }
}
