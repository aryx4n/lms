package io.github.aryx4n.lms.routes;

import io.github.aryx4n.lms.controllers.StudentController;
import io.github.aryx4n.lms.middlewares.AuthMiddleware;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.Router;

public class StudentRouter {

    public static Router create(StudentRepository studentRepo) {
        Router router = new Router();
        StudentController ctrl = new StudentController(studentRepo);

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
