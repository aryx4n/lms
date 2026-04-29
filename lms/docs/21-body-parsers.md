# Body Parsers — text() and raw()

Expressify has two body-parser middlewares that cover use cases beyond JSON and forms:

| Middleware | What it reads | Access method |
|---|---|---|
| `Expressify.json()` | `application/json` bodies | `req.bodyAs(Class)` |
| `Expressify.urlencoded()` | `application/x-www-form-urlencoded` | `req.body("field")` |
| **`Expressify.text()`** | **Plain-text bodies** (`text/plain`, etc.) | **`req.text()`** |
| **`Expressify.raw()`** | **Binary bodies** (`application/octet-stream`, etc.) | **`req.rawBytes()`** |

---

## text() — Plain Text Body Parser

Use `Expressify.text()` when your clients send plain text — for example, a CSV upload, an XML payload, or any non-JSON text format.

### Basic setup

```java
app.use(Expressify.text());
```

After registering, use `req.text()` in your route handler to read the body:

```java
app.post("/notes", (req, res) -> {
    String note = req.text();   // the raw text sent by the client
    System.out.println("Note: " + note);
    res.json(Map.of("saved", note));
});
```

Send a request like this:
```
POST /notes
Content-Type: text/plain

Hello, this is my note!
```

### Default behaviour

Without any options, `Expressify.text()` uses these defaults (same as Express.js):

| Option | Default | What it means |
|---|---|---|
| `type` | `"text/plain"` | Only parses requests with this Content-Type |
| `defaultCharset` | `"utf-8"` | Decodes bytes as UTF-8 |
| `limit` | `"100kb"` | Rejects bodies over 100 KB with HTTP 413 |
| `inflate` | `true` | Automatically decompresses gzip / deflate bodies |

---

## text() — All Options

### type — Control which Content-Type to accept

By default, only `text/plain` is parsed. You can change this to accept any content type.

**Accept a different type:**
```java
app.use(Expressify.text(TextOptions.builder()
    .type("text/csv")
    .build()));
```

Now `req.text()` is only populated for requests with `Content-Type: text/csv`. All other content types are ignored (body stays empty string).

**Accept any text type using a wildcard:**
```java
app.use(Expressify.text(TextOptions.builder()
    .type("text/*")   // matches text/plain, text/csv, text/html, text/xml, etc.
    .build()));
```

**Accept every request regardless of Content-Type:**
```java
app.use(Expressify.text(TextOptions.builder()
    .type("*/*")
    .build()));
```

**Accept multiple types (any one of them):**
```java
app.use(Expressify.text(TextOptions.builder()
    .types("text/plain", "application/xml", "text/csv")
    .build()));
```

### defaultCharset — Decode with a specific character set

The charset is normally read from the `Content-Type` header (e.g., `text/plain; charset=iso-8859-1`). If the header has no charset, the `defaultCharset` is used.

```java
app.use(Expressify.text(TextOptions.builder()
    .defaultCharset("ISO-8859-1")   // use Latin-1 if no charset in Content-Type
    .build()));
```

Most of the time you can leave this as the default `"utf-8"`.

### limit — Reject large bodies early

```java
app.use(Expressify.text(TextOptions.builder()
    .limit("500kb")   // reject bodies over 500 KB with HTTP 413
    .build()));
```

Accepted suffixes: `b` (bytes), `kb`, `mb`, `gb`, or a plain number of bytes.

```java
.limit("200b")      // 200 bytes
.limit("10kb")      // 10 kilobytes
.limit("2mb")       // 2 megabytes
```

When the body is over the limit, Expressify automatically responds with:
```json
{ "error": "Payload Too Large", "limit": "500kb", "received": 614400 }
```

### inflate — Handle compressed request bodies

HTTP clients can compress their request body with gzip or deflate and set a `Content-Encoding` header. With `inflate: true` (the default), Expressify automatically decompresses the body before giving it to your handler.

```java
// Default — inflate is already true, but shown here for clarity
app.use(Expressify.text(TextOptions.builder()
    .inflate(true)
    .build()));
```

To **reject** compressed bodies instead of decompressing them, set `inflate: false`:

```java
app.use(Expressify.text(TextOptions.builder()
    .inflate(false)
    .build()));
```

When a compressed body arrives and `inflate` is `false`, Expressify responds with **HTTP 415 Unsupported Media Type**.

### verify — Validate the raw bytes before parsing

The `verify` callback runs **after** the body is read, but **before** `req.text()` is made available to your handler. You receive the raw bytes and can inspect or reject them.

```java
app.use(Expressify.text(TextOptions.builder()
    .verify((req, res, buf, encoding) -> {
        // buf = the raw bytes of the body
        // encoding = the charset name (e.g. "utf-8")
        if (buf.length == 0) {
            throw new RuntimeException("Body must not be empty");
        }
    })
    .build()));
```

If `verify` throws any exception, Expressify **stops parsing** and forwards the exception to your error handler. The route handler is never called.

A practical use: reject bodies that don't start with an expected prefix:

```java
.verify((req, res, buf, enc) -> {
    String start = new String(buf, 0, Math.min(buf.length, 5), enc);
    if (!start.equals("DATA:")) {
        throw new IllegalArgumentException("Invalid body format");
    }
})
```

---

## text() — Reading the Body

After the middleware runs, call `req.text()` in your route:

```java
app.post("/csv-upload",
    Expressify.text(TextOptions.builder().type("text/csv").build()),
    (req, res, next) -> {
        String csv = req.text();
        String[] rows = csv.split("\n");
        res.json(Map.of("rowCount", rows.length));
    }
);
```

**If the Content-Type does not match** the configured type, `req.text()` returns an **empty string** — the body is not parsed. This matches Express.js behaviour, where `req.body` stays `undefined`.

---

## text() — Full Example

Accept CSV uploads, validate the size, and echo back the row count:

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import io.github.dhruvrawatdev.expressify.middleware.TextOptions;

app.post("/upload-csv",
    Expressify.text(TextOptions.builder()
        .type("text/csv")
        .limit("1mb")
        .defaultCharset("utf-8")
        .verify((req, res, buf, enc) -> {
            if (buf.length == 0) throw new RuntimeException("Empty file");
        })
        .build()),
    (req, res, next) -> {
        String csv  = req.text();
        long  rows  = csv.lines().count();
        res.status(200).json(Map.of("rowsReceived", rows));
    }
);
```

---

## raw() — Binary Body Parser

Use `Expressify.raw()` when clients send binary data — image bytes, PDF files, firmware updates, custom binary protocols, or any non-text payload.

### Basic setup

```java
app.use(Expressify.raw());
```

After registering, call `req.rawBytes()` in your handler to get the bytes:

```java
app.post("/upload-binary", (req, res) -> {
    byte[] data = req.rawBytes();
    System.out.println("Received " + data.length + " bytes");
    res.json(Map.of("byteLength", data.length));
});
```

Send a request like:
```
POST /upload-binary
Content-Type: application/octet-stream

<binary data here>
```

### Default behaviour

| Option | Default | What it means |
|---|---|---|
| `type` | `"application/octet-stream"` | Only parses requests with this Content-Type |
| `limit` | `"100kb"` | Rejects bodies over 100 KB with HTTP 413 |
| `inflate` | `true` | Automatically decompresses gzip / deflate bodies |

---

## raw() — All Options

All options work the same as `text()`, except there is no `defaultCharset` (bytes have no charset).

### type — Control which Content-Type to accept

```java
// Accept only PDF uploads
app.use(Expressify.raw(RawOptions.builder()
    .type("application/pdf")
    .build()));

// Accept any image format using a wildcard
app.use(Expressify.raw(RawOptions.builder()
    .type("image/*")   // matches image/png, image/jpeg, image/gif, etc.
    .build()));

// Accept multiple binary types
app.use(Expressify.raw(RawOptions.builder()
    .types("application/octet-stream", "application/pdf", "image/png")
    .build()));

// Accept everything
app.use(Expressify.raw(RawOptions.builder()
    .type("*/*")
    .build()));
```

### limit — Reject oversized uploads

```java
app.use(Expressify.raw(RawOptions.builder()
    .limit("5mb")   // reject binary bodies over 5 MB
    .build()));
```

### inflate — Handle compressed binary data

Same as `text()`. Compressed binary uploads are automatically decompressed when `inflate` is `true`. Setting `inflate(false)` rejects any request with `Content-Encoding: gzip` or `Content-Encoding: deflate` with HTTP 415.

```java
app.use(Expressify.raw(RawOptions.builder()
    .inflate(false)   // reject compressed uploads
    .build()));
```

### verify — Validate bytes before accepting

```java
app.use(Expressify.raw(RawOptions.builder()
    .verify((req, res, buf, enc) -> {
        // Check PNG magic bytes: 0x89 50 4E 47
        if (buf.length < 4
            || buf[0] != (byte) 0x89
            || buf[1] != 'P'
            || buf[2] != 'N'
            || buf[3] != 'G') {
            throw new RuntimeException("Not a valid PNG file");
        }
    })
    .build()));
```

---

## raw() — Reading the Body

Call `req.rawBytes()` in your handler. You get a `byte[]`:

```java
app.post("/process-image",
    Expressify.raw(RawOptions.builder().type("image/*").build()),
    (req, res, next) -> {
        byte[] imageBytes = req.rawBytes();
        // save to disk, pass to an image library, etc.
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        res.json(Map.of("byteLength", imageBytes.length, "base64", base64));
    }
);
```

**If Content-Type does not match**, `req.rawBytes()` returns an **empty byte array** — matching Express.js where `req.body` stays `undefined`.

---

## raw() — Full Example

Accept image uploads, verify the magic bytes, and save to disk:

```java
import io.github.dhruvrawatdev.expressify.Expressify;
import io.github.dhruvrawatdev.expressify.middleware.RawOptions;
import java.nio.file.Files;
import java.nio.file.Path;

app.post("/upload-image",
    Expressify.raw(RawOptions.builder()
        .type("image/*")
        .limit("10mb")
        .verify((req, res, buf, enc) -> {
            if (buf.length < 4) throw new RuntimeException("File too small");
        })
        .build()),
    (req, res, next) -> {
        byte[] bytes = req.rawBytes();
        Path dest = Path.of("uploads", System.currentTimeMillis() + ".bin");
        Files.write(dest, bytes);
        res.status(201).json(Map.of(
            "saved",      dest.toString(),
            "byteLength", bytes.length
        ));
    }
);
```

---

## Route-Level vs Global Registration

You can register these middlewares **globally** (runs for every request) or **per route** (runs only on that specific route).

**Global registration** — use this when many routes accept the same body format:
```java
app.use(Expressify.text());   // all routes can call req.text()
app.use(Expressify.raw());    // all routes can call req.rawBytes()
```

**Per-route registration** — use this when only one or two routes need binary or text parsing:
```java
app.post("/webhook",
    Expressify.raw(),          // raw() only for this route
    (req, res, next) -> {
        byte[] body = req.rawBytes();
        // verify webhook signature, process binary payload
        res.send("ok");
    }
);

app.post("/upload-csv",
    Expressify.text(TextOptions.builder().type("text/csv").build()),
    (req, res, next) -> {
        String csv = req.text();
        res.json(Map.of("lines", csv.lines().count()));
    }
);
```

Per-route registration is preferred when you need different options on different routes (e.g., different limits or types).

---

## Type Mismatch Behaviour

This is the same as Express.js:

- If the request `Content-Type` **does not match** the configured `type`, the middleware **skips parsing** and calls the next handler.
- `req.text()` returns `""` (empty string).
- `req.rawBytes()` returns `new byte[0]` (empty array).

```java
// This middleware is configured for text/plain
app.use(Expressify.text());

app.post("/echo", (req, res) -> {
    String body = req.text();
    // body == ""   if client sends Content-Type: application/json
    // body == text if client sends Content-Type: text/plain
    res.send(body);
});
```

---

## Compressed Request Bodies (inflate)

Most HTTP clients don't compress request bodies, but some do — especially when sending large payloads. The `inflate` option handles this:

| `Content-Encoding` header | `inflate: true` (default) | `inflate: false` |
|---|---|---|
| Not set (normal) | Body is read as-is | Body is read as-is |
| `gzip` | Decompressed automatically | **HTTP 415** |
| `deflate` | Decompressed automatically | **HTTP 415** |

---

## Combining Body Parsers

You can register all four body parsers globally without conflict. Each one checks the `Content-Type` header and only activates when it matches:

```java
app.use(Expressify.json());          // handles application/json
app.use(Expressify.urlencoded());    // handles application/x-www-form-urlencoded
app.use(Expressify.text());          // handles text/plain
app.use(Expressify.raw());           // handles application/octet-stream
```

Requests with a different Content-Type pass through all four parsers silently. Only the matching one processes the body.

---

## Quick Reference

### TextOptions

```java
TextOptions.builder()
    .type("text/plain")       // Single Content-Type to match (wildcards OK: "text/*")
    .types("a/b", "c/d")     // Multiple Content-Types (any match triggers parsing)
    .defaultCharset("utf-8") // Fallback charset if not in Content-Type header
    .limit("100kb")          // Max body size (b, kb, mb, gb, or raw bytes)
    .inflate(true)           // true = decompress gzip/deflate; false = reject with 415
    .verify((req, res, buf, enc) -> { /* throw to reject */ })
    .build()
```

### RawOptions

```java
RawOptions.builder()
    .type("application/octet-stream")  // Single Content-Type (wildcards OK: "image/*")
    .types("application/pdf", "image/png")  // Multiple types
    .limit("100kb")                    // Max body size
    .inflate(true)                     // true = decompress; false = reject with 415
    .verify((req, res, buf, enc) -> { /* throw to reject */ })
    .build()
```

### Request methods

```java
req.text()       // String — populated after Expressify.text() middleware
req.rawBytes()   // byte[] — populated after Expressify.raw() middleware
```
