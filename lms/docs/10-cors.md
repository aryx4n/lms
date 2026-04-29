# CORS

CORS (Cross-Origin Resource Sharing) controls which frontend domains are allowed to call your API. Browsers block requests from different origins by default — CORS is how you tell the browser to allow them.

You need CORS when your frontend (React, Vue, Angular) runs on a different port or domain than your backend. For example, frontend on `localhost:5173` calling a backend on `localhost:3000`.

---

## Import

```java
import io.github.dhruvrawatdev.expressify.middleware.Cors;
import io.github.dhruvrawatdev.expressify.middleware.CorsOptions;
```

Register CORS middleware **before** your routes.

---

## Allow All Origins (Development Only)

```java
app.use(Cors.allow());
```

This reflects the `Origin` header back from every request and sets `Access-Control-Allow-Credentials: true`. Any website can call your API.

**Do not use `Cors.allow()` in production** — it allows any website to make requests to your server.

---

## Single Allowed Origin (Production)

```java
app.use(Cors.configure(CorsOptions.builder()
    .origin("http://localhost:5173")                     // your frontend URL
    .methods("GET", "POST", "PUT", "DELETE", "OPTIONS")  // allowed methods
    .headers("Content-Type", "Authorization")            // allowed request headers
    .credentials(true)    // required if frontend sends cookies or Authorization header
    .maxAge(86400)        // browser caches preflight result for 1 day (less traffic)
    .build()));
```

---

## Multiple Allowed Origins

```java
app.use(Cors.configure(CorsOptions.builder()
    .origins("https://myapp.com", "https://admin.myapp.com", "http://localhost:5173")
    .methods("GET", "POST", "PUT", "DELETE", "OPTIONS")
    .headers("Content-Type", "Authorization")
    .credentials(true)
    .build()));
```

---

## Expose Custom Response Headers to the Browser

By default, browsers only allow JavaScript to read a small set of response headers. Use `exposedHeaders` to make your custom headers readable:

```java
app.use(Cors.configure(CorsOptions.builder()
    .origin("http://localhost:5173")
    .exposedHeaders("X-Total-Count", "X-Request-Id", "X-Page")
    .build()));
```

Now your frontend JS can read these headers via `response.headers.get("X-Total-Count")`.

---

## Per-Route CORS

Apply CORS only to specific routes instead of globally:

```java
// Public endpoint — any origin allowed
app.get("/api/public",
    Cors.allow(),
    (req, res) -> res.json(publicData)
);

// Private endpoint — only trusted origin
app.post("/api/private",
    Cors.configure(CorsOptions.builder()
        .origin("https://trusted.com")
        .credentials(true)
        .build()),
    (req, res) -> res.json(privateData)
);
```

---

## CorsOptions Reference

| Option | Type | Description |
|--------|------|-------------|
| `origin(String)` | String | Single allowed origin |
| `origins(String...)` | String... | Multiple allowed origins |
| `methods(String...)` | String... | Allowed HTTP methods |
| `headers(String...)` | String... | Allowed request headers |
| `exposedHeaders(String...)` | String... | Response headers readable by browser JS |
| `credentials(boolean)` | boolean | Allow cookies and Authorization headers |
| `maxAge(int)` | int | Preflight cache duration in seconds |

---

## Common Mistake: Credentials + Wildcard

If your frontend sends cookies or an `Authorization` header, you **must** set `credentials(true)` AND use a specific origin. Browsers reject the wildcard `*` when credentials are involved.

```java
// WRONG — browsers will reject this
CorsOptions.builder()
    .origin("*")
    .credentials(true)
    .build()

// CORRECT
CorsOptions.builder()
    .origin("http://localhost:5173")
    .credentials(true)
    .build()
```

---

## What CORS Actually Does

When a browser makes a cross-origin request:

1. **Simple requests** (GET, POST with basic headers) — browser sends the request and checks the `Access-Control-Allow-Origin` response header.
2. **Preflight requests** (PUT, DELETE, custom headers) — browser sends an OPTIONS request first to ask "am I allowed?". Your server must respond with the correct CORS headers. Expressify handles this automatically.

If the CORS middleware rejects an origin (because it's not in your allowed list), no CORS headers are set and the browser blocks the response.
