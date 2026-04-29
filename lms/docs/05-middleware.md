# Middleware

Middleware are functions that run on every request before (or after) your route handlers. They can read the request, modify it, send an early response, or pass control to the next handler with `next.run()`.

---

## Middleware Signatures

```java
// 3-param — full control; must explicitly call next.run() to continue
(req, res, next) -> {
    // do something
    next.run();    // continue to the next handler
}

// 2-param — Expressify calls next.run() automatically when the handler returns,
//            UNLESS a response was already sent
(req, res) -> {
    // send a response here, or Expressify will automatically call next.run()
    res.send("done");
}
```

Use 3-param for all middleware. Use 2-param for final route handlers that always send a response.

---

## Built-in Middleware

### Logger

Logs every request — method, path, status code, and response time.

```java
app.use(Expressify.logger("dev"));       // colored output: GET /path 200 5ms
app.use(Expressify.logger("tiny"));      // minimal: GET /path 200 5ms
app.use(Expressify.logger("combined"));  // Apache combined log format
```

### JSON Body Parser

Enables `req.bodyAs()` for `application/json` requests. Register this before any route that reads a JSON body.

```java
app.use(Expressify.json());
// Now routes can call: req.bodyAs(MyClass.class) or req.bodyAs(Map.class)
```

### URL-Encoded Body Parser

Enables `req.body("field")` for HTML form submissions.

**Flat mode (default)** — simple `key=value` forms:
```java
app.use(Expressify.urlencoded());
// req.body("fieldName")   → first value
// req.bodyAll("field")    → all values for a repeated field
// req.bodyAsForm()        → all fields as a flat Map
```

**Extended mode** — supports nested bracket notation:
```java
import io.github.dhruvrawatdev.expressify.middleware.UrlencodedOptions;

app.use(Expressify.urlencoded(UrlencodedOptions.builder()
    .extended(true)
    .build()));
// user[name]=alice&tags[]=java → { "user": { "name": "alice" }, "tags": ["java"] }
// req.bodyAsForm()   → nested Map<String, Object>
```

| Form field | Flat mode | Extended mode |
|---|---|---|
| `name=alice` | `req.body("name")` → `"alice"` | same |
| `color=red&color=blue` | `req.bodyAll("color")` → `["red","blue"]` | same |
| `user[name]=alice` | literal key `"user[name]"` | `{ "user": { "name": "alice" } }` |
| `tags[]=a&tags[]=b` | not parsed | `{ "tags": ["a","b"] }` |

### Text Body Parser

Parses plain-text request bodies and makes them available via `req.text()`. Use this for plain-text, CSV, XML, or any non-JSON text format.

```java
app.use(Expressify.text());
// Routes can now call: String body = req.text();
```

**With options:**
```java
import io.github.dhruvrawatdev.expressify.middleware.TextOptions;

app.use(Expressify.text(TextOptions.builder()
    .type("text/csv")          // parse only text/csv (default: text/plain)
    .defaultCharset("utf-8")   // charset if not in Content-Type (default: utf-8)
    .limit("500kb")            // reject bodies over 500 KB with 413 (default: 100kb)
    .inflate(true)             // auto-decompress gzip/deflate (default: true)
    .build()));
```

| Builder method | What it does |
|---|---|
| `.type("text/*")` | Accepts any `text/*` type (wildcard) |
| `.types("text/plain", "application/xml")` | Accepts multiple types |
| `.defaultCharset("ISO-8859-1")` | Use Latin-1 when charset is absent |
| `.limit("1mb")` | 413 if body over limit |
| `.inflate(false)` | 415 if body is compressed |
| `.verify((req, res, buf, enc) -> { ... })` | Throw to reject the body |

See [Body Parsers](21-body-parsers.md) for full documentation.

### Raw Binary Body Parser

Parses binary request bodies (images, PDFs, custom binary formats) and makes them available via `req.rawBytes()`.

```java
app.use(Expressify.raw());
// Routes can now call: byte[] data = req.rawBytes();
```

**With options:**
```java
import io.github.dhruvrawatdev.expressify.middleware.RawOptions;

app.use(Expressify.raw(RawOptions.builder()
    .type("application/pdf")   // parse only PDFs (default: application/octet-stream)
    .limit("5mb")              // reject bodies over 5 MB
    .inflate(true)             // auto-decompress gzip/deflate
    .build()));
```

| Builder method | What it does |
|---|---|
| `.type("image/*")` | Accepts any image type (wildcard) |
| `.types("application/pdf", "image/png")` | Accepts multiple types |
| `.limit("10mb")` | 413 if body over limit |
| `.inflate(false)` | 415 if body is compressed |
| `.verify((req, res, buf, enc) -> { ... })` | Throw to reject the body |

See [Body Parsers](21-body-parsers.md) for full documentation.

### Cookie Parser

Undertow already parses cookies automatically, so `req.cookie()` works without this middleware. Include it for completeness.

```java
app.use(Expressify.cookieParser());
```

### Body Size Limit

Rejects requests with a body larger than the specified size with HTTP 413.

```java
app.use(Expressify.bodyLimit("1mb"));    // reject bodies over 1 MB
app.use(Expressify.bodyLimit("512kb"));  // reject bodies over 512 KB
app.use(Expressify.bodyLimit("10mb"));   // accept bodies up to 10 MB
```

Accepted suffixes: `b`, `kb`, `mb`, `gb`, or a raw byte count like `"65536"`.

### Session

See [Sessions & Cookies](09-sessions-cookies.md) for full details.

```java
import io.github.dhruvrawatdev.expressify.middleware.SessionOptions;

app.use(Expressify.session(SessionOptions.builder()
    .secret("your-long-secret-key-change-in-production")  // required
    .maxAge(24 * 3600)                                     // session lifetime in seconds
    .httpOnly(true)
    .sameSite("Lax")
    .secure(false)    // set true in production (HTTPS)
    .build()));
```

### Static Files

See [Static Files](12-static-files.md) for full details.

```java
app.use(Expressify.static_("src/main/resources/public"));
```

---

## Middleware from Other Packages

These are separate from `Expressify.*` but commonly used:

```java
// Security headers
app.use(Helmet.defaults());

// CORS
app.use(Cors.configure(CorsOptions.builder()
    .origin("http://localhost:5173")
    .credentials(true)
    .build()));

// Rate limiting
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(100)
    .build()));

// Response compression
app.use(Compression.defaults());
```

---

## AppMiddleware Bundle

`AppMiddleware` is a convenience class that bundles common middleware together so you don't have to register them one by one.

```java
import io.github.dhruvrawatdev.expressify.middleware.AppMiddleware;
```

### Production bundle

Helmet + Compression + JSON + URL-encoded + combined logger:

```java
AppMiddleware.production().forEach(app::use);
```

### Development bundle

JSON + URL-encoded + dev logger (no Helmet or Compression):

```java
AppMiddleware.development().forEach(app::use);
```

### Custom bundle

Pick exactly which middleware to include:

```java
import io.github.dhruvrawatdev.expressify.middleware.AppOptions;

AppMiddleware.configure(AppOptions.builder()
    .logger("dev")
    .helmet(true)
    .compression(true)
    .rateLimit(true)
    .rateLimiterOptions(RateLimiterOptions.builder()
        .windowMs(60_000)
        .max(100)
        .build())
    .cors(true)
    .corsOptions(CorsOptions.builder()
        .origin("http://localhost:5173")
        .credentials(true)
        .build())
    .json(true)
    .urlencoded(true)
    .cookieParser(true)
    .build()
).forEach(app::use);
```

See [AppMiddleware](20-app-middleware.md) for full details.

---

## Custom Middleware

### Global — runs on every request

```java
app.use((req, res, next) -> {
    System.out.println("[" + req.method() + "] " + req.path());
    next.run();   // MUST call this to continue
});
```

### Path-scoped — runs only when path starts with a prefix

```java
app.use("/admin", (req, res, next) -> {
    if (req.session("role") == null) {
        res.status(401).json(Map.of("error", "Login required"));
        return;        // stop the chain — do NOT call next.run()
    }
    next.run();
});
```

### Passing data to later handlers

```java
app.use((req, res, next) -> {
    String token = req.header("Authorization");
    if (token != null && token.startsWith("Bearer ")) {
        User user = tokenService.verify(token.substring(7));
        req.locals().put("user", user);   // store in req.locals()
    }
    next.run();
});

app.get("/profile", (req, res) -> {
    User user = (User) req.locals().get("user");
    if (user == null) {
        res.status(401).json(Map.of("error", "Not logged in"));
        return;
    }
    res.json(user);
});
```

### Reusable middleware class

```java
public class AuthMiddleware {

    public static RouteHandler requireLogin() {
        return (req, res, next) -> {
            if (req.session("userId") == null) {
                res.status(401).json(Map.of("error", "Login required"));
                return;
            }
            next.run();
        };
    }

    public static RouteHandler requireRole(String role) {
        return (req, res, next) -> {
            if (!role.equals(req.session("role"))) {
                res.status(403).json(Map.of("error", role + " role required"));
                return;
            }
            next.run();
        };
    }
}
```

Use it on specific routes:

```java
app.get("/dashboard",
    AuthMiddleware.requireLogin(),
    (req, res) -> res.send("Welcome")
);

app.delete("/users/:id",
    AuthMiddleware.requireLogin(),
    AuthMiddleware.requireRole("admin"),
    (req, res) -> res.status(204).end()
);
```

---

## Registering Multiple at Once

```java
app.use(
    Expressify.logger("dev"),
    Expressify.json(),
    Expressify.urlencoded()
);
```

---

## Stopping the Chain

To stop processing and send a response, simply do NOT call `next.run()`:

```java
app.use((req, res, next) -> {
    if (isBanned(req.ip())) {
        res.status(403).send("Forbidden");
        return;       // chain stops here
    }
    next.run();       // chain continues
});
```

---

## Registration Order

Middleware and routes run in the exact order they are registered.

```java
// CORRECT
app.use(Expressify.logger("dev"));    // 1. runs first on every request
app.use(Expressify.json());           // 2. parses body
app.use(Expressify.session(...));     // 3. attaches session
app.get("/api/user", handler);        // 4. runs after all middleware above

// WRONG — json() is after the route, so that route cannot read JSON bodies
app.get("/api/user", handler);
app.use(Expressify.json());
```

### Recommended order for a production server

```java
app.use(Expressify.logger("dev"));       // 1. logging
app.use(Helmet.defaults());              // 2. security headers
app.use(Compression.defaults());         // 3. response compression
app.use(RateLimiter.configure(...));     // 4. rate limiting
app.use(Cors.configure(...));            // 5. CORS
app.use(Expressify.json());             // 6. JSON body parser
app.use(Expressify.urlencoded());       // 7. form body parser
app.use(Expressify.text());            // 8. plain-text body parser
app.use(Expressify.raw());             // 9. binary body parser
app.use(Expressify.cookieParser());     // 10. cookies
app.use(Expressify.session(...));       // 11. sessions
// ── routes ──
app.use("/api/users", userRouter);
// ── 404 catch-all ──
app.use((req, res, next) -> res.status(404).send("Not Found"));
// ── error handler LAST ──
app.error((err, req, res, next) -> { ... });
```
