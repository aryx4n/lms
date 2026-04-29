# Getting Started

Expressify is a Java web framework inspired by Express.js. It runs on an embedded Undertow server — no separate server install needed. You add it as a Maven dependency, write Java code, and run with `mvn exec:java`.

## Requirements

- Java 17 or higher
- Maven 3.6+

## Add Expressify to Your Project

Here is a complete minimal `pom.xml` that works out of the box:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
             http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.example</groupId>
    <artifactId>my-app</artifactId>
    <version>1.0.0</version>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>io.github.dhruvrawatdev</groupId>
            <artifactId>expressify</artifactId>
            <version>1.0.1</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <!-- lets you run the app with: mvn compile exec:java -->
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>3.1.0</version>
                <configuration>
                    <mainClass>com.example.Main</mainClass>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

Change `com.example.Main` to match where your `Main` class lives.

> **Database drivers are not included.** Expressify is the web layer only — add your own database dependency separately.

```xml
<!-- MySQL -->
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>8.0.33</version>
</dependency>

<!-- PostgreSQL -->
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <version>42.7.3</version>
</dependency>

<!-- H2 (in-memory, great for prototyping and tests) -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <version>2.2.224</version>
</dependency>
```

---

## Your First Server

Create `Main.java`:

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Expressify app = new Expressify();

        // Middleware first — always before routes
        app.use(Expressify.logger("dev"));
        app.use(Expressify.json());
        app.use(Expressify.urlencoded());

        // Routes
        app.get("/", (req, res) -> res.send("Hello, World!"));
        app.get("/ping", (req, res) -> res.json(Map.of("status", "ok")));

        // Start server
        app.listen(3000, () -> System.out.println("Server running on http://localhost:3000"));
    }
}
```

Run with:

```
mvn exec:java
```

You should see `Server running on http://localhost:3000` in the terminal. Open a browser and visit `http://localhost:3000` — you'll see "Hello, World!".

---

## Typical Full-Featured Server

Here's what a real API server looks like with auth, routes, and error handling:

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import io.github.dhruvrawatdev.expressify.middleware.*;
import java.util.Map;

public class Main {
    public static void main(String[] args) {

        Expressify app = new Expressify();

        // ── Middleware ───────────────────────────────────────
        app.use(Expressify.logger("dev"));
        app.use(Expressify.json());
        app.use(Expressify.urlencoded());
        app.use(Expressify.cookieParser());
        app.use(Expressify.session(SessionOptions.builder()
            .secret("change-this-in-production")
            .maxAge(24 * 3600)
            .httpOnly(true)
            .build()));
        app.use(Cors.configure(CorsOptions.builder()
            .origin("http://localhost:5173")
            .credentials(true)
            .build()));

        // ── Routes ──────────────────────────────────────────
        app.use("/api/auth",     AuthRouter.create());
        app.use("/api/users",    UserRouter.create());
        app.use("/api/products", ProductRouter.create());

        // ── 404 catch-all ───────────────────────────────────
        app.use((req, res, next) -> {
            res.status(404).json(Map.of("error", "Not found: " + req.path()));
        });

        // ── Global error handler (must be last) ─────────────
        app.error((err, req, res, next) -> {
            if (err instanceof NotFoundException) {
                res.status(404).json(Map.of("error", err.getMessage()));
            } else if (err instanceof ValidationException ve) {
                res.status(400).json(Map.of("error", ve.getMessage(), "field", ve.getField()));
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

## Recommended Project Layout

```
my-project/
├── pom.xml
└── src/main/java/com/example/
    ├── Main.java                    ← entry point — wires everything together
    ├── model/
    │   ├── User.java
    │   └── Product.java
    ├── dto/
    │   ├── UserDto.java
    │   └── ProductDto.java
    ├── repository/
    │   ├── UserRepository.java      ← database access
    │   └── ProductRepository.java
    ├── routes/
    │   ├── AuthRouter.java          ← one Router class per feature
    │   ├── UserRouter.java
    │   └── ProductRouter.java
    └── middleware/
        └── AuthMiddleware.java      ← reusable middleware (auth guards, etc.)
```

Keep `Main.java` as the entry point that only wires things together. All the actual logic lives in routers and repositories.

---

## Middleware Registration Order

Always register in this order inside `main()`:

```java
// 1. Logger — first so it logs every request
app.use(Expressify.logger("dev"));

// 2. Body parsers — before any route that reads req.body() or req.bodyAs()
app.use(Expressify.json());
app.use(Expressify.urlencoded());

// 3. Cookies and sessions — before any route that uses req.cookie() or req.session()
app.use(Expressify.cookieParser());
app.use(Expressify.session(...));

// 4. CORS — before routes
app.use(Cors.configure(...));

// 5. Your routes
app.use("/api/users", userRouter);

// 6. 404 catch-all — after all routes
app.use((req, res, next) -> res.status(404).send("Not Found"));

// 7. Error handler — must be last
app.error((err, req, res, next) -> { ... });
```

**Order matters.** If you put `json()` after a route, that route cannot read JSON bodies.

---

## Starting and Stopping the Server

```java
app.listen(3000);                                            // start, no callback
app.listen(3000, () -> System.out.println("Ready"));         // start with callback
app.run(3000, () -> System.out.println("Ready"));            // alias for listen()

app.stop();                                                  // gracefully shut down
```

---

## What's Included

| Feature | How to use |
|---------|-----------|
| Routing | `app.get()`, `app.post()`, `app.route()` |
| JSON | `app.use(Expressify.json())` |
| Form body | `app.use(Expressify.urlencoded())` |
| Sessions | `app.use(Expressify.session(...))` |
| Cookies | `res.cookie()`, `req.cookie()` |
| CORS | `app.use(Cors.configure(...))` |
| File uploads | `Multer.diskStorage(...)` |
| Static files | `app.use(Expressify.static_(...))` |
| Template engines | Thymeleaf, Pebble, JTE, FreeMarker |
| Security headers | `app.use(Helmet.defaults())` |
| Rate limiting | `app.use(RateLimiter.configure(...))` |
| Compression | `app.use(Compression.defaults())` |
| Modular routers | `new Router()` |
| Error handling | `app.error((err, req, res, next) -> ...)` |
