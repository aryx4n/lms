# AppMiddleware Bundle

`AppMiddleware` is a convenience class that bundles common middleware together so you don't have to register them one by one in `Main.java`. It is ideal for getting a production-ready or development-ready server up quickly.

---

## Import

```java
import io.github.dhruvrawatdev.expressify.middleware.AppMiddleware;
import io.github.dhruvrawatdev.expressify.middleware.AppOptions;
```

---

## Production Bundle

Includes: combined logger + Helmet + Compression + JSON + URL-encoded parser.

```java
AppMiddleware.production().forEach(app::use);
```

This is equivalent to:

```java
app.use(Expressify.logger("combined"));
app.use(Helmet.defaults());
app.use(Compression.defaults());
app.use(Expressify.json());
app.use(Expressify.urlencoded());
```

Use `production()` for deployed servers where you want security headers and response compression enabled by default.

---

## Development Bundle

Includes: dev logger + JSON + URL-encoded parser. No Helmet, no Compression.

```java
AppMiddleware.development().forEach(app::use);
```

This is equivalent to:

```java
app.use(Expressify.logger("dev"));
app.use(Expressify.json());
app.use(Expressify.urlencoded());
```

Use `development()` during local development when you don't want security headers blocking your scripts or slowing down hot-reload.

---

## Custom Bundle

Pick exactly which middleware to include and configure each one:

```java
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

---

## AppOptions Reference

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `logger` | String | null | Logger format: "dev", "tiny", "combined". null = no logger |
| `helmet` | boolean | false | Enable Helmet security headers |
| `helmetOptions` | HelmetOptions | defaults | Custom Helmet configuration |
| `compression` | boolean | false | Enable response compression |
| `compressionOptions` | CompressionOptions | defaults | Custom compression settings |
| `rateLimit` | boolean | false | Enable rate limiting |
| `rateLimiterOptions` | RateLimiterOptions | defaults | Custom rate limit settings |
| `cors` | boolean | false | Enable CORS |
| `corsOptions` | CorsOptions | null | Custom CORS settings (required if cors=true) |
| `json` | boolean | false | Enable JSON body parser |
| `urlencoded` | boolean | false | Enable URL-encoded body parser |
| `cookieParser` | boolean | false | Enable cookie parser |

---

## Registration Order

`AppMiddleware` always registers middleware in this fixed order, regardless of which options you enable:

1. Logger
2. Helmet
3. Compression
4. Rate Limiter
5. CORS
6. JSON parser
7. URL-encoded parser
8. Cookie parser

This order is intentional — logging happens first, security headers before routes, body parsing before handlers that read the body.

---

## Full Example

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import io.github.dhruvrawatdev.expressify.middleware.*;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Expressify app = new Expressify();

        // One call sets up all common middleware
        AppMiddleware.configure(AppOptions.builder()
            .logger("dev")
            .helmet(true)
            .compression(true)
            .json(true)
            .urlencoded(true)
            .cookieParser(true)
            .cors(true)
            .corsOptions(CorsOptions.builder()
                .origin("http://localhost:5173")
                .credentials(true)
                .build())
            .rateLimit(true)
            .rateLimiterOptions(RateLimiterOptions.builder()
                .windowMs(60_000)
                .max(200)
                .build())
            .build()
        ).forEach(app::use);

        // Then add sessions (AppMiddleware doesn't include sessions)
        app.use(Expressify.session(SessionOptions.builder()
            .secret("your-secret-key")
            .maxAge(86400)
            .build()));

        // Routes
        app.use("/api/auth",     AuthRouter.create());
        app.use("/api/users",    UserRouter.create());
        app.use("/api/products", ProductRouter.create());

        // 404
        app.use((req, res, next) -> {
            res.status(404).json(Map.of("error", "Not found: " + req.path()));
        });

        // Error handler
        app.error((err, req, res, next) -> {
            res.status(500).json(Map.of("error", "Internal Server Error"));
        });

        app.listen(3000, () -> System.out.println("Server running on http://localhost:3000"));
    }
}
```

> **Note:** Session middleware is not included in `AppMiddleware` because session configuration (secret key, cookie options) is always app-specific. Register it separately after the bundle.

---

## When to Use

| Use case | Recommended |
|----------|-------------|
| Quick prototype | `AppMiddleware.development()` |
| Production API | `AppMiddleware.production()` or `configure(...)` |
| Full control over every setting | Register each middleware manually |
