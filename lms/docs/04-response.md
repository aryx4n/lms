# Response API

The `res` object is available in every handler. Use it to build and send the HTTP response back to the client.

---

## Sending Text

```java
res.send("Hello, World!")        // 200 OK with plain-text body
res.send(201, "Created")         // custom status + plain-text body
```

---

## Sending JSON

```java
res.json(Map.of("name", "Alice"))              // 200 OK with JSON body
res.json(201, Map.of("id", 1))                 // custom status + JSON
res.json(List.of("apple", "banana"))           // arrays work too
res.status(404).json(Map.of("error", "Not found"))
```

Jackson serializes whatever you pass — Maps, Lists, POJOs, and primitives all work automatically.

---

## Setting a Status Code

`status()` returns `res` so you can chain it:

```java
res.status(201).json(created)
res.status(404).send("Not found")
res.status(204).end()
```

Read the current status code:

```java
int code = res.getStatus();   // e.g. 200
```

---

## Ending Without a Body

Use this for responses that have no content — for example, a successful DELETE.

```java
res.end()           // 200 with empty body
res.end(204)        // 204 No Content (standard for DELETE)
```

---

## Redirects

```java
res.redirect("/login")           // 302 Found (temporary redirect)
res.redirect(301, "/new-url")    // 301 Moved Permanently
res.redirect(307, "/temp")       // 307 (preserves the HTTP method)
```

---

## Setting Response Headers

```java
res.header("X-Request-Id", "abc-123")    // set a single header
res.header("X-Custom", "value")

res.getHeader("Content-Type")            // read a header you already set
res.removeHeader("X-Powered-By")         // remove a header
```

All three return `res` so they can be chained:

```java
res.status(201)
   .header("Location", "/api/users/42")
   .json(created);
```

## Vary Header

Use `vary()` when a response changes based on a request header. This tells caches to store separate versions.

```java
res.vary("Accept-Encoding")    // each call adds to the Vary header
res.vary("Origin")             // result: Vary: Accept-Encoding, Origin
```

---

## Cookies

### Setting a Cookie

```java
// Simple — session cookie (expires when browser closes)
res.cookie("theme", "dark");

// With options
res.cookie("auth", token, CookieOptions.builder()
    .maxAge(7 * 24 * 3600)   // 7 days in seconds
    .httpOnly(true)           // JavaScript cannot read this cookie
    .secure(false)            // set true in production (HTTPS only)
    .path("/")
    .sameSite("Lax")
    .build());

// Signed cookie — HMAC-SHA256 signature appended
res.cookie("userId", "42", CookieOptions.builder()
    .signed(true)
    .secret("your-signing-secret")
    .httpOnly(true)
    .maxAge(7 * 24 * 3600)
    .build());
```

### Removing a Cookie

```java
res.clearCookie("theme");
res.clearCookie("auth");
```

---

## Setting Content-Type

```java
res.type("application/pdf");
res.type("text/csv");
res.type("text/plain");
```

---

## Sending Files

```java
res.sendFile("/absolute/path/to/file.pdf")   // streams the file inline (browser opens it)
res.download("/absolute/path/to/report.csv") // triggers browser Save As dialog
```

Both methods detect the `Content-Type` automatically from the file extension.

---

## Rendering Templates

Requires a template engine to be configured — see [Template Engines](11-template-engines.md).

```java
// Default engine, no data
res.render("about");

// Default engine with model data
Map<String, Object> model = new HashMap<>();
model.put("username", "Alice");
model.put("items", List.of("Task 1", "Task 2"));
res.render("home", model);

// Force a specific engine for this render only
res.render("invoice", model, "freemarker");
res.render("email",   model, "pebble");
```

Template names are always referenced **without the file extension** — the engine appends it.

---

## Streaming Response Body

For sending large data or continuously generated output.

### Write raw bytes directly

```java
res.header("Content-Type", "text/event-stream");
res.write("data: hello\n\n".getBytes());
res.write("data: world\n\n".getBytes());
```

### Pipe an InputStream

Reads the stream and sends it to the client chunk by chunk.

```java
try (InputStream in = new FileInputStream("/path/to/large-file.bin")) {
    res.type("application/octet-stream");
    res.pipe(in);
}
```

> Note: `res.write()` and `res.pipe()` bypass the response buffer. If you are using the [Compression middleware](16-compression.md), those responses will **not** be compressed — compression only works with `res.send()`, `res.json()`, etc.

---

## Checking If Response Was Already Sent

Once you call `send()`, `json()`, `redirect()`, `end()`, or `sendFile()`, the response is committed and cannot be changed.

```java
if (!res.isCommitted()) {
    res.send("fallback");
}
```

---

## Chaining

`status()`, `header()`, `type()`, `vary()`, and `removeHeader()` all return `res`:

```java
res.status(201)
   .header("Location", "/api/users/42")
   .header("X-Request-Id", "abc")
   .type("application/json")
   .json(created);
```

---

## Status Code Reference

| Code | Meaning | When to use |
|------|---------|-------------|
| 200 | OK | Successful GET, PUT, or PATCH |
| 201 | Created | Successful POST — resource was created |
| 204 | No Content | Successful DELETE — no body |
| 301 | Moved Permanently | URL changed forever |
| 302 | Found | Temporary redirect |
| 304 | Not Modified | Client cache is still valid |
| 400 | Bad Request | Invalid input from client |
| 401 | Unauthorized | Not logged in |
| 403 | Forbidden | Logged in but not allowed |
| 404 | Not Found | Resource doesn't exist |
| 409 | Conflict | Duplicate resource |
| 413 | Content Too Large | Body size exceeded limit |
| 422 | Unprocessable Entity | Validation error |
| 429 | Too Many Requests | Rate limited |
| 500 | Internal Server Error | Server-side bug |

---

## Quick Reference

| Method | Description |
|--------|-------------|
| `res.send("text")` | Send plain text (200) |
| `res.send(status, "text")` | Send plain text with status |
| `res.json(data)` | Send JSON (200) |
| `res.json(status, data)` | Send JSON with status |
| `res.status(code)` | Set status code (chainable) |
| `res.getStatus()` | Read current status code |
| `res.end()` | Empty 200 response |
| `res.end(status)` | Empty response with given status |
| `res.redirect(url)` | 302 redirect |
| `res.redirect(status, url)` | redirect with specific status |
| `res.header(name, value)` | Set response header |
| `res.getHeader(name)` | Read a header you set |
| `res.removeHeader(name)` | Remove a header |
| `res.vary(field)` | Add a Vary header field |
| `res.type(contentType)` | Set Content-Type |
| `res.cookie(name, value)` | Set a cookie |
| `res.cookie(name, value, opts)` | Set a cookie with options |
| `res.clearCookie(name)` | Remove a cookie |
| `res.sendFile(path)` | Stream a file inline |
| `res.download(path)` | Stream a file as download |
| `res.render(name)` | Render a template |
| `res.render(name, model)` | Render with model data |
| `res.render(name, model, engine)` | Render with specific engine |
| `res.write(bytes)` | Write raw bytes (streaming) |
| `res.pipe(inputStream)` | Pipe an InputStream to response |
| `res.isCommitted()` | Has response already been sent? |
