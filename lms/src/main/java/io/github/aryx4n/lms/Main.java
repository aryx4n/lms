package io.github.aryx4n.lms;

import io.github.aryx4n.lms.middlewares.AuthMiddleware;
import io.github.aryx4n.lms.models.*;
import io.github.aryx4n.lms.routes.*;
import io.github.dhruvrawatdev.expressify.Expressify;
import io.github.dhruvrawatdev.expressify.middleware.SessionOptions;

public class Main {
    public static void main(String[] args) {

        Expressify app = new Expressify();

        // ── Template Engine ──────────────────────────────────────────────
        app.set("view engine", "thymeleaf");
        app.set("views", "src/main/resources/templates");

        // ── Middleware ───────────────────────────────────────────────────
        app.use(Expressify.logger("dev"));
        app.use(Expressify.json());
        app.use(Expressify.urlencoded());
        app.use(Expressify.cookieParser());
        app.use(Expressify.session(SessionOptions.builder()
            .secret("lms-secret-key-change-in-production")
            .maxAge(8 * 3600)
            .httpOnly(true)
            .build()));

        // ── Repositories ─────────────────────────────────────────────────
        BookRepository         bookRepo         = new BookRepository();
        StudentRepository      studentRepo      = new StudentRepository();
        IssueRepository        issueRepo        = new IssueRepository();
        AdminRepository        adminRepo        = new AdminRepository();
        StudentIssueRepository studentIssueRepo = new StudentIssueRepository();

        // ── DB Migrations ─────────────────────────────────────────────────
        studentRepo.ensurePasswordColumn();
        bookRepo.mergeDuplicates();   // merge any pre-existing duplicate book rows

        // ── Auth routes (public — no session required) ───────────────────
        app.use("/auth", AuthRouter.create(adminRepo, studentRepo, studentIssueRepo));

        // ── Student portal ───────────────────────────────────────────────
        app.use("/my-issues", StudentPortalRouter.create(studentIssueRepo, bookRepo, issueRepo));

        // ── Admin routes (protected inside each router) ──────────────────
        app.use("/",         DashboardRouter.create(bookRepo, studentRepo, issueRepo));
        app.use("/books",    BookRouter.create(bookRepo));
        app.use("/students", StudentRouter.create(studentRepo));
        app.use("/issues",   IssueRouter.create(issueRepo, bookRepo, studentRepo));

        // ── 404 catch-all ─────────────────────────────────────────────────
        app.use((req, res, next) -> {
            res.status(404).send("404 — Page not found: " + req.path());
        });

        // ── Global error handler ──────────────────────────────────────────
        app.error((err, req, res, next) -> {
            err.printStackTrace();
            res.status(500).send("Internal Server Error: " + err.getMessage());
        });

        app.listen(3000, () -> System.out.println("📚 LMS running on http://localhost:3000"));
    }
}