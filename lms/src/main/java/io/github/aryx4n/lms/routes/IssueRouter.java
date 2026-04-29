package io.github.aryx4n.lms.routes;

import io.github.aryx4n.lms.controllers.IssueController;
import io.github.aryx4n.lms.middlewares.AuthMiddleware;
import io.github.aryx4n.lms.models.BookRepository;
import io.github.aryx4n.lms.models.IssueRepository;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.Router;

public class IssueRouter {

    public static Router create(IssueRepository issueRepo, BookRepository bookRepo, StudentRepository studentRepo) {
        Router router = new Router();
        IssueController ctrl = new IssueController(issueRepo, bookRepo, studentRepo);

        router.use(AuthMiddleware.requireAdmin());  // protect all routes
        router.get("/",            ctrl.list());
        router.get("/issue",       ctrl.showIssueForm());
        router.post("/issue",      ctrl.issueBook());
        router.post("/:id/return", ctrl.returnBook());

        return router;
    }
}
