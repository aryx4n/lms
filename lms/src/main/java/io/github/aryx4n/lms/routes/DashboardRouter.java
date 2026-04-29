package io.github.aryx4n.lms.routes;

import io.github.aryx4n.lms.controllers.DashboardController;
import io.github.aryx4n.lms.middlewares.AuthMiddleware;
import io.github.aryx4n.lms.models.BookRepository;
import io.github.aryx4n.lms.models.IssueRepository;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.Router;

public class DashboardRouter {

    public static Router create(BookRepository bookRepo, StudentRepository studentRepo, IssueRepository issueRepo) {
        Router router = new Router();
        DashboardController ctrl = new DashboardController(bookRepo, studentRepo, issueRepo);

        router.use(AuthMiddleware.requireAdmin());  // protect all routes below
        router.get("/", ctrl.index());

        return router;
    }
}
