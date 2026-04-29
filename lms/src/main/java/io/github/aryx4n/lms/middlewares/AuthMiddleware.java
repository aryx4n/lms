package io.github.aryx4n.lms.middlewares;

import io.github.dhruvrawatdev.expressify.RouteHandler;

public class AuthMiddleware {

    /** Protects admin routes — redirects to /auth/login if not logged in as admin */
    public static RouteHandler requireAdmin() {
        return (req, res, next) -> {
            Object role = req.session("role");
            if (!"admin".equals(role)) {
                res.redirect("/auth/login?error=Please+login+as+admin+to+continue");
                return;
            }
            next.run();
        };
    }

    /** Protects student routes — redirects to /auth/student-login if not logged in as student */
    public static RouteHandler requireStudent() {
        return (req, res, next) -> {
            Object role = req.session("role");
            if (!"student".equals(role) && !"admin".equals(role)) {
                res.redirect("/auth/student-login?error=Please+login+to+continue");
                return;
            }
            next.run();
        };
    }
}
