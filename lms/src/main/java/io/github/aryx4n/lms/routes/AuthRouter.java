package io.github.aryx4n.lms.routes;

import io.github.aryx4n.lms.controllers.AuthController;
import io.github.aryx4n.lms.models.AdminRepository;
import io.github.aryx4n.lms.models.StudentIssueRepository;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.Router;

public class AuthRouter {

    public static Router create(AdminRepository adminRepo, StudentRepository studentRepo,
                                StudentIssueRepository studentIssueRepo) {
        Router router = new Router();
        AuthController ctrl = new AuthController(adminRepo, studentRepo, studentIssueRepo);

        // Admin login
        router.get("/login",          ctrl.showAdminLogin());
        router.post("/login",         ctrl.adminLogin());

        // Student login
        router.get("/student-login",  ctrl.showStudentLogin());
        router.post("/student-login", ctrl.studentLogin());

        // Logout (works for both)
        router.post("/logout",        ctrl.logout());

        return router;
    }
}
