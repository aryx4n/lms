# Routes — Full API Wiring Examples

This page puts everything together. It shows how to organize routes, controllers, and routers for a real multi-resource REST API, including a complete `Main.java` you can copy and adapt.

---

## Full REST Resource — Users

```java
// routes/UserRouter.java
public class UserRouter {
    public static Router create(UserRepository repo) {
        Router         router = new Router();
        UserController ctrl   = new UserController(repo);

        router.get("/",       ctrl.getAll());    // GET    /api/users
        router.get("/:id",    ctrl.getById());   // GET    /api/users/:id
        router.post("/",      ctrl.create());    // POST   /api/users
        router.put("/:id",    ctrl.update());    // PUT    /api/users/:id
        router.patch("/:id",  ctrl.patch());     // PATCH  /api/users/:id
        router.delete("/:id", ctrl.delete());    // DELETE /api/users/:id

        return router;
    }
}
```

---

## Auth Routes

```java
// routes/AuthRouter.java
public class AuthRouter {
    public static Router create(UserRepository repo) {
        Router         router = new Router();
        AuthController ctrl   = new AuthController(repo);

        router.post("/register", ctrl.register());   // POST /api/auth/register
        router.post("/login",    ctrl.login());      // POST /api/auth/login
        router.post("/logout",   ctrl.logout());     // POST /api/auth/logout
        router.get("/me",        ctrl.me());         // GET  /api/auth/me

        return router;
    }
}
```

---

## Protected Routes with Auth Guard

```java
// routes/AdminRouter.java
public class AdminRouter {
    public static Router create(UserRepository repo) {
        Router          router    = new Router();
        AdminController adminCtrl = new AdminController();
        UserController  userCtrl  = new UserController(repo);

        router.use(adminCtrl.requireAdmin());      // all routes below require admin role

        router.get("/users",        userCtrl.getAll());
        router.delete("/users/:id", userCtrl.delete());
        router.get("/dashboard",    adminCtrl.dashboard());

        return router;
    }
}
```

---

## Routes with Multiple Middleware

Pass middleware handlers directly before the final handler in any route:

```java
router.post(
    "/upload",
    upload.single("file"),     // Multer middleware — handles multipart
    rateLimiter,               // rate limit middleware
    authGuard,                 // auth check middleware
    ctrl.handleUpload()        // final handler
);
```

All handlers before the last one must call `next.run()` to continue.

---

## Versioned API

```java
// routes/ApiV1Router.java
public class ApiV1Router {
    public static Router create(UserRepository userRepo, ProductRepository productRepo) {
        Router api = new Router();

        api.use("/auth",     AuthRouter.create(userRepo));
        api.use("/users",    UserRouter.create(userRepo));
        api.use("/products", ProductRouter.create(productRepo));

        return api;
    }
}
```

Mount in `Main.java`:

```java
app.use("/api/v1", ApiV1Router.create(userRepo, productRepo));
app.use("/api/v2", ApiV2Router.create(userRepo, productRepo));
```

---

## Complete Main.java

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import io.github.dhruvrawatdev.expressify.middleware.*;
import java.util.Map;

public class Main {
    public static void main(String[] args) {

        Expressify app = new Expressify();

        // ── Middleware ──────────────────────────────────────────
        app.use(Expressify.logger("dev"));
        app.use(Helmet.defaults());
        app.use(Compression.defaults());
        app.use(Expressify.json());
        app.use(Expressify.urlencoded());
        app.use(Expressify.cookieParser());
        app.use(Expressify.session(SessionOptions.builder()
            .secret("change-this-in-production")
            .maxAge(3600)
            .build()));
        app.use(Cors.configure(CorsOptions.builder()
            .origin("http://localhost:5173")
            .credentials(true)
            .build()));
        app.use(Expressify.static_("src/main/resources/public"));

        // ── Repositories ────────────────────────────────────────
        UserRepository    userRepo    = new UserRepository();
        ProductRepository productRepo = new ProductRepository();

        // ── Routes ──────────────────────────────────────────────
        app.use("/api/auth",     AuthRouter.create(userRepo));
        app.use("/api/users",    UserRouter.create(userRepo));
        app.use("/api/products", ProductRouter.create(productRepo));
        app.use("/admin",        AdminRouter.create(userRepo));

        // ── 404 catch-all ───────────────────────────────────────
        app.use((req, res, next) -> {
            res.status(404).json(Map.of("error", "Not Found: " + req.path()));
        });

        // ── Global error handler (must be last) ─────────────────
        app.error((err, req, res, next) -> {
            if (err instanceof NotFoundException) {
                res.status(404).json(Map.of("error", err.getMessage()));
            } else if (err instanceof ValidationException ve) {
                res.status(400).json(Map.of(
                    "error",  ve.getMessage(),
                    "field",  ve.getField()
                ));
            } else if (err instanceof MulterException me) {
                res.status(400).json(Map.of("error", me.getMessage(), "code", me.getCode()));
            } else {
                err.printStackTrace();
                res.status(500).json(Map.of("error", "Internal Server Error"));
            }
        });

        app.listen(3000, () -> System.out.println("Server running on http://localhost:3000"));
    }
}
```

---

## REST Naming Conventions

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/users` | List all users |
| GET | `/api/users/:id` | Get a single user |
| POST | `/api/users` | Create a new user |
| PUT | `/api/users/:id` | Replace a user (full update) |
| PATCH | `/api/users/:id` | Partially update a user |
| DELETE | `/api/users/:id` | Delete a user |
| POST | `/api/auth/login` | Log in |
| POST | `/api/auth/logout` | Log out |
| POST | `/api/auth/register` | Register |
| GET | `/api/auth/me` | Get the current logged-in user |

---

## File Layout

```
com/example/
    routes/
        AuthRouter.java
        UserRouter.java
        ProductRouter.java
        OrderRouter.java
        AdminRouter.java
        ApiV1Router.java         ← optional version aggregator
    controller/
        AuthController.java
        UserController.java
        ProductController.java
        AdminController.java
    repository/
        UserRepository.java
        ProductRepository.java
    model/
        User.java
        Product.java
    dto/
        UserDto.java
        ProductDto.java
    Main.java
```

Keep routers as thin wiring files — no business logic inside a router. Logic goes in the controller; database access goes in the repository.
