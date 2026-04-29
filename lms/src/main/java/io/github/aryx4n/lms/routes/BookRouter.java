package io.github.aryx4n.lms.routes;

import io.github.aryx4n.lms.controllers.BookController;
import io.github.aryx4n.lms.middlewares.AuthMiddleware;
import io.github.aryx4n.lms.models.BookRepository;
import io.github.dhruvrawatdev.expressify.Router;

public class BookRouter {

    public static Router create(BookRepository bookRepo) {
        Router router = new Router();
        BookController ctrl = new BookController(bookRepo);

        router.use(AuthMiddleware.requireAdmin());  // protect all routes
        router.get("/",            ctrl.list());
        router.get("/add",         ctrl.showAddForm());
        router.post("/add",        ctrl.create());
        router.get("/:id/edit",    ctrl.showEditForm());
        router.post("/:id/edit",   ctrl.update());
        router.post("/:id/delete", ctrl.delete());

        return router;
    }
}
