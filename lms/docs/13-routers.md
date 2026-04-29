# Modular Routers

As your app grows, putting all routes in `Main.java` becomes messy. A `Router` lets you split routes into separate files — one file per feature (users, products, auth, etc.). Each file is independent and easy to read. `Main.java` just mounts them.

---

## Creating a Router

```java
import io.github.dhruvrawatdev.expressify.Router;

public class UserRouter {
    public static Router create() {
        Router router = new Router();

        // GET /api/users
        router.get("/", (req, res) -> {
            res.json(userRepo.findAll());
        });

        // GET /api/users/:id
        router.get("/:id", (req, res) -> {
            User user = userRepo.findById(req.param("id"));
            if (user == null) throw new NotFoundException("User not found");
            res.json(user);
        });

        // POST /api/users
        router.post("/", (req, res) -> {
            UserDto dto = req.bodyAs(UserDto.class);
            User created = userRepo.create(dto);
            res.status(201).json(created);
        });

        // PUT /api/users/:id
        router.put("/:id", (req, res) -> {
            UserDto dto = req.bodyAs(UserDto.class);
            User updated = userRepo.update(req.param("id"), dto);
            res.json(updated);
        });

        // PATCH /api/users/:id
        router.patch("/:id", (req, res) -> {
            UserDto dto = req.bodyAs(UserDto.class);
            User updated = userRepo.patch(req.param("id"), dto);
            res.json(updated);
        });

        // DELETE /api/users/:id
        router.delete("/:id", (req, res) -> {
            userRepo.delete(req.param("id"));
            res.status(204).end();
        });

        return router;
    }
}
```

---

## Mounting Routers

```java
// In Main.java
app.use("/api/users",    UserRouter.create());
app.use("/api/products", ProductRouter.create());
app.use("/api/orders",   OrderRouter.create());
app.use("/admin",        AdminRouter.create());
```

Paths inside the router are **relative to the mount point**:

| Router path | Mount point | Final URL |
|-------------|-------------|-----------|
| `router.get("/")` | `/api/users` | `GET /api/users` |
| `router.get("/:id")` | `/api/users` | `GET /api/users/42` |
| `router.post("/")` | `/api/users` | `POST /api/users` |
| `router.delete("/:id")` | `/api/users` | `DELETE /api/users/42` |

---

## Supported Methods in Router

Routers support the same methods as the main app:

```java
Router router = new Router();

router.get("/",        handler);
router.post("/",       handler);
router.put("/:id",     handler);
router.delete("/:id",  handler);
router.patch("/:id",   handler);
router.options("/",    handler);
router.all("/",        handler);   // any HTTP method

router.use(middleware);            // router-level middleware (runs before all routes in this router)
router.use("/sub", handler);       // path-scoped middleware inside this router
```

---

## Router-Level Middleware

Add middleware that runs for all routes in a specific router:

```java
public class AdminRouter {
    public static Router create() {
        Router router = new Router();

        // This middleware runs BEFORE every route in this router
        router.use((req, res, next) -> {
            if (!"admin".equals(req.session("role"))) {
                res.status(403).json(Map.of("error", "Admin access required"));
                return;    // stop
            }
            next.run();
        });

        router.get("/users",        userCtrl.getAll());
        router.delete("/users/:id", userCtrl.delete());
        router.get("/dashboard",    adminCtrl.dashboard());

        return router;
    }
}
```

Any route registered after the `router.use()` call is protected by that middleware.

---

## Nested Routers

Mount a router inside another router for versioned or deeply nested APIs:

```java
// Group all v1 routes into one router
Router apiV1 = new Router();
apiV1.use("/users",    UserRouter.create());
apiV1.use("/products", ProductRouter.create());
apiV1.use("/auth",     AuthRouter.create());

// Mount the version router on the app
app.use("/api/v1", apiV1);

// Results in:
// GET  /api/v1/users
// GET  /api/v1/users/:id
// POST /api/v1/auth/login
// etc.
```

---

## Example: Auth Router

```java
public class AuthRouter {
    public static Router create() {
        Router router = new Router();

        router.post("/register", (req, res) -> {
            UserDto dto = req.bodyAs(UserDto.class);
            if (userRepo.existsByEmail(dto.getEmail()))
                throw new ValidationException("email", "Email already taken");
            User user = userRepo.create(dto);
            res.status(201).json(Map.of("message", "Account created"));
        });

        router.post("/login", (req, res) -> {
            String email    = req.body("email");
            String password = req.body("password");
            User user = userRepo.authenticate(email, password);
            if (user == null) {
                res.status(401).json(Map.of("error", "Invalid credentials"));
                return;
            }
            req.session("userId", user.getId());
            req.session("role",   user.getRole());
            res.json(Map.of("message", "Login successful"));
        });

        router.post("/logout", (req, res) -> {
            req.session().clear();
            res.json(Map.of("message", "Logged out"));
        });

        router.get("/me", (req, res) -> {
            Integer userId = req.session("userId");
            if (userId == null) {
                res.status(401).json(Map.of("error", "Not logged in"));
                return;
            }
            res.json(userRepo.findById(userId));
        });

        return router;
    }
}
```

Mount it:

```java
app.use("/api/auth", AuthRouter.create());
// Gives you: POST /api/auth/register, POST /api/auth/login,
//            POST /api/auth/logout, GET /api/auth/me
```

---

## Recommended File Layout

```
com/example/
    routes/
        AuthRouter.java
        UserRouter.java
        ProductRouter.java
        OrderRouter.java
        AdminRouter.java
    Main.java
```

One file per resource. Keep routers as thin wiring files — no business logic. Logic goes in controllers or services.

---

## Full Main.java Wiring

```java
public class Main {
    public static void main(String[] args) {
        Expressify app = new Expressify();

        // Middleware
        app.use(Expressify.logger("dev"));
        app.use(Expressify.json());
        app.use(Expressify.urlencoded());
        app.use(Expressify.session(SessionOptions.builder()
            .secret("my-secret")
            .maxAge(86400)
            .build()));
        app.use(Cors.configure(CorsOptions.builder()
            .origin("http://localhost:5173")
            .credentials(true)
            .build()));

        // Routes
        app.use("/api/auth",     AuthRouter.create());
        app.use("/api/users",    UserRouter.create());
        app.use("/api/products", ProductRouter.create());
        app.use("/admin",        AdminRouter.create());

        // 404
        app.use((req, res, next) -> {
            res.status(404).json(Map.of("error", "Not found: " + req.path()));
        });

        // Error handler
        app.error((err, req, res, next) -> {
            if (err instanceof NotFoundException)
                res.status(404).json(Map.of("error", err.getMessage()));
            else
                res.status(500).json(Map.of("error", "Internal Server Error"));
        });

        app.listen(3000, () -> System.out.println("Server running on http://localhost:3000"));
    }
}
```
