# Expressify Documentation

> A Java backend framework inspired by Express.js, built on embedded Undertow.  
> No external server needed — add the dependency, write Java, run.

---

## Quick Start

```xml
<dependency>
    <groupId>io.github.dhruvrawatdev</groupId>
    <artifactId>expressify</artifactId>
    <version>1.0.1</version>
</dependency>
```

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Expressify app = new Expressify();

        app.use(Expressify.logger("dev"));
        app.use(Expressify.json());

        app.get("/", (req, res) -> res.send("Hello!"));
        app.get("/ping", (req, res) -> res.json(Map.of("status", "ok")));

        app.listen(3000, () -> System.out.println("Running on http://localhost:3000"));
    }
}
```

Run with `mvn compile exec:java`. Java 17+ required.

---

## Topics

| # | File | What it covers |
|---|------|----------------|
| 1 | [Getting Started](01-getting-started.md) | Maven setup, complete pom.xml, first server, project layout, middleware order |
| 2 | [Routing](02-routing.md) | HTTP methods, route params, query params, route builder, wildcards, matching order |
| 3 | [Request API](03-request.md) | Every method on the `req` object — body, params, headers, cookies, files, session |
| 4 | [Response API](04-response.md) | Every method on the `res` object — send, json, redirect, cookies, file, streaming |
| 5 | [Middleware](05-middleware.md) | Built-in middleware, custom middleware, ordering, AppMiddleware bundle |
| 6 | [Error Handling](06-error-handling.md) | throw, next.error(), global error handler, 404 catch-all, custom exceptions |
| 7 | [JSON](07-json.md) | Parsing JSON bodies, sending JSON responses, DTOs, common patterns |
| 8 | [File Uploads](08-file-uploads.md) | Multer, disk storage, memory storage, file filters, size limits |
| 9 | [Sessions & Cookies](09-sessions-cookies.md) | Session setup, read/write/clear, signed cookies, CookieOptions |
| 10 | [CORS](10-cors.md) | Allow all, custom origins, per-route CORS, credentials |
| 11 | [Template Engines](11-template-engines.md) | Thymeleaf, Pebble, JTE, FreeMarker — setup, syntax, choosing one |
| 12 | [Static Files](12-static-files.md) | Serving files, URL prefix, cache headers, dotfiles |
| 13 | [Modular Routers](13-routers.md) | Router, mount paths, router-level middleware, nested routers |
| 14 | [Security — Helmet](14-helmet.md) | Security headers, CSP, HSTS, dev vs production config |
| 15 | [Rate Limiting](15-rate-limiter.md) | IP limiting, custom keys, skip rules, custom store |
| 16 | [Compression](16-compression.md) | gzip/deflate response compression, threshold, filters |
| 17 | [Models](17-models.md) | POJOs, DTOs, validation, API response envelope, pagination |
| 18 | [Controllers](18-controllers.md) | Handler classes, auth guards, file upload controllers |
| 19 | [Routes — Full Examples](19-routes.md) | Full REST wiring, versioned APIs, complete Main.java |
| 20 | [AppMiddleware Bundle](20-app-middleware.md) | One-call middleware bundles for dev and production |
| 21 | [Body Parsers — text() & raw()](21-body-parsers.md) | Plain-text and binary body parsing, all options, inflate, verify |

---

## What's Included

| Feature | How to use |
|---------|-----------|
| Routing | `app.get()`, `app.post()`, `app.route()` |
| JSON body | `app.use(Expressify.json())` |
| Form body | `app.use(Expressify.urlencoded())` |
| Plain-text body | `app.use(Expressify.text())` |
| Binary body | `app.use(Expressify.raw())` |
| Sessions | `app.use(Expressify.session(...))` |
| Cookies | `res.cookie()`, `req.cookie()` |
| CORS | `app.use(Cors.configure(...))` |
| File uploads | `Multer.diskStorage(...)` or `Multer.memoryStorage(...)` |
| Static files | `app.use(Expressify.static_(...))` |
| Template engines | Thymeleaf, Pebble, JTE, FreeMarker |
| Security headers | `app.use(Helmet.defaults())` |
| Rate limiting | `app.use(RateLimiter.configure(...))` |
| Compression | `app.use(Compression.defaults())` |
| Modular routers | `new Router()` |
| Error handling | `app.error((err, req, res, next) -> ...)` |
| Middleware bundle | `AppMiddleware.production()` / `AppMiddleware.development()` |

---

## Framework Highlights

- No annotations, no XML, no DI container — plain Java code
- Express.js API style adapted for Java 17+
- Embedded Undertow server — single JAR, no external server install
- Full Multer file upload parity: single, array, fields, none, any
- Four built-in template engines: Thymeleaf, Pebble, JTE, FreeMarker
- Session, CORS, Helmet, Rate Limiting, Compression — all built in
- Modular routing with nested routers and router-level middleware
- Full body parser suite: JSON, URL-encoded, plain-text, and raw binary
