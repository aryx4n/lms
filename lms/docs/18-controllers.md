# Controllers

When you write all your handler logic directly inside a router, the router file becomes long and hard to read. A controller is a plain Java class that holds the actual logic for one resource (users, products, orders, etc.). The router stays as a short wiring file, and the controller holds the code.

Each method in a controller returns a `RouteHandler` — a lambda that you pass directly into a router method.

---

## Basic Controller

```java
public class UserController {

    private final UserRepository repo;

    public UserController(UserRepository repo) {
        this.repo = repo;
    }

    public RouteHandler getAll() {
        return (req, res) -> res.json(repo.findAll());
    }

    public RouteHandler getById() {
        return (req, res) -> {
            User user = repo.findById(req.param("id"));
            if (user == null) throw new NotFoundException("User not found");
            res.json(user);
        };
    }

    public RouteHandler create() {
        return (req, res) -> {
            UserDto dto = req.bodyAs(UserDto.class);
            User created = repo.create(dto);
            res.status(201).json(created);
        };
    }

    public RouteHandler update() {
        return (req, res) -> {
            UserDto dto     = req.bodyAs(UserDto.class);
            User    updated = repo.update(req.param("id"), dto);
            res.json(updated);
        };
    }

    public RouteHandler patch() {
        return (req, res) -> {
            UserDto dto     = req.bodyAs(UserDto.class);
            User    updated = repo.patch(req.param("id"), dto);
            res.json(updated);
        };
    }

    public RouteHandler delete() {
        return (req, res) -> {
            repo.delete(req.param("id"));
            res.status(204).end();
        };
    }
}
```

---

## Wiring a Controller into a Router

```java
public class UserRouter {
    public static Router create(UserRepository repo) {
        Router         router = new Router();
        UserController ctrl   = new UserController(repo);

        router.get("/",       ctrl.getAll());
        router.get("/:id",    ctrl.getById());
        router.post("/",      ctrl.create());
        router.put("/:id",    ctrl.update());
        router.patch("/:id",  ctrl.patch());
        router.delete("/:id", ctrl.delete());

        return router;
    }
}
```

Mount in `Main.java`:

```java
UserRepository userRepo = new UserRepository();
app.use("/api/users", UserRouter.create(userRepo));
```

---

## Auth Guard Controller

Keep auth checks inside a controller method and pass them as middleware in the router:

```java
public class AdminController {

    public RouteHandler requireAdmin() {
        return (req, res, next) -> {
            if (!"admin".equals(req.session("role"))) {
                res.status(403).json(Map.of("error", "Admin access required"));
                return;   // stop the chain
            }
            next.run();
        };
    }

    public RouteHandler dashboard() {
        return (req, res) -> res.json(Map.of("message", "Welcome to the admin dashboard"));
    }

    public RouteHandler deleteUser() {
        return (req, res) -> {
            // delete logic here
            res.status(204).end();
        };
    }
}
```

```java
public class AdminRouter {
    public static Router create(UserRepository repo) {
        Router          router    = new Router();
        AdminController adminCtrl = new AdminController();
        UserController  userCtrl  = new UserController(repo);

        router.use(adminCtrl.requireAdmin());       // protects ALL routes in this router

        router.get("/dashboard",    adminCtrl.dashboard());
        router.get("/users",        userCtrl.getAll());
        router.delete("/users/:id", userCtrl.delete());

        return router;
    }
}
```

---

## Auth Controller

```java
public class AuthController {

    private final UserRepository repo;

    public AuthController(UserRepository repo) {
        this.repo = repo;
    }

    public RouteHandler register() {
        return (req, res) -> {
            UserDto dto = req.bodyAs(UserDto.class);
            if (repo.existsByEmail(dto.getEmail()))
                throw new ValidationException("email", "Email already taken");
            User user = repo.create(dto);
            res.status(201).json(Map.of("message", "Account created", "id", user.getId()));
        };
    }

    public RouteHandler login() {
        return (req, res) -> {
            String email    = req.body("email");
            String password = req.body("password");
            User   user     = repo.authenticate(email, password);
            if (user == null) {
                res.status(401).json(Map.of("error", "Invalid credentials"));
                return;
            }
            req.session("userId", user.getId());
            req.session("role",   user.getRole());
            res.json(Map.of("message", "Login successful"));
        };
    }

    public RouteHandler logout() {
        return (req, res) -> {
            req.session().clear();
            res.json(Map.of("message", "Logged out"));
        };
    }

    public RouteHandler me() {
        return (req, res) -> {
            Object userId = req.session("userId");
            if (userId == null) {
                res.status(401).json(Map.of("error", "Not logged in"));
                return;
            }
            res.json(repo.findById(userId.toString()));
        };
    }
}
```

---

## Controller with File Upload

```java
public class AvatarController {

    private final Multer upload = Multer.diskStorage(
        MultipartOptions.builder()
            .destination("uploads/avatars/")
            .filename((req, file) -> System.currentTimeMillis() + "-" + file.getOriginalName())
            .allowedTypes("image/jpeg", "image/png", "image/webp")
            .maxSize(2 * 1024 * 1024)
            .build()
    );

    public RouteHandler uploadMiddleware() {
        return upload.single("avatar");   // pass as middleware before the handler
    }

    public RouteHandler handleUpload() {
        return (req, res) -> {
            UploadedFile file = req.file("avatar");
            if (file == null) {
                res.status(400).json(Map.of("error", "No file uploaded"));
                return;
            }
            res.json(Map.of(
                "filename", file.getFilename(),
                "size",     file.getSize(),
                "path",     file.getPath()
            ));
        };
    }
}
```

Wire both into one route:

```java
AvatarController avatarCtrl = new AvatarController();
router.post("/avatar", avatarCtrl.uploadMiddleware(), avatarCtrl.handleUpload());
```

---

## Recommended File Layout

```
com/example/
    controller/
        AuthController.java
        UserController.java
        ProductController.java
        AdminController.java
        AvatarController.java
    routes/
        AuthRouter.java
        UserRouter.java
        ProductRouter.java
        AdminRouter.java
    Main.java
```

Keep each controller focused on one resource. If a controller grows beyond ~150 lines, split it by sub-concern. Keep routers as thin wiring files — no logic, just route registration.
