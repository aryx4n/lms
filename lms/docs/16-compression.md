# Compression

When your server sends a JSON response or HTML page, the response body can be large. Compression middleware automatically compresses that body with gzip or deflate before sending it. The browser decompresses it transparently. The result: faster responses and less bandwidth used.

In production, enabling compression typically reduces JSON and HTML response sizes by **60–80%**.

It mirrors the [compression](https://github.com/expressjs/compression) npm package.

---

## Import

```java
import io.github.dhruvrawatdev.expressify.middleware.Compression;
import io.github.dhruvrawatdev.expressify.middleware.CompressionOptions;
```

Register Compression **after the logger, before routes**:

```java
app.use(Expressify.logger("dev"));     // logger first
app.use(Compression.defaults());       // then compression
app.use(Expressify.json());
// ... other middleware and routes
```

---

## Enable with Defaults

```java
app.use(Compression.defaults());   // gzip, threshold 1 KB, compression level 6
```

---

## How It Works

1. Compression checks if the client sends an `Accept-Encoding: gzip` or `deflate` header.
2. If yes, it buffers the full response body produced by your route handler.
3. After the handler finishes, it compresses the buffered body.
4. It sends the compressed body with a `Content-Encoding` header.
5. If the client doesn't support compression (no `Accept-Encoding`), the body is sent uncompressed.

---

## What Gets Compressed

Only compressible content types are compressed by default:

- `text/*` — HTML, CSS, plain text, XML
- `application/json`
- `application/javascript`
- `application/xml`
- `image/svg+xml`

Binary types (PNG, JPEG, video, ZIP) are skipped — they're already compressed and recompressing them wastes CPU without saving size.

---

## Custom Options

```java
app.use(Compression.configure(CompressionOptions.builder()
    .threshold(512)    // only compress responses larger than 512 bytes (default 1024)
    .level(9)          // compression level: 1 (fastest) to 9 (smallest) — default 6
    .build()));
```

---

## Skip Compression for Specific Responses

```java
app.use(Compression.configure(CompressionOptions.builder()
    .threshold(1024)
    .filter((req, res) -> {
        // Return false to skip compression for this particular request
        return !req.path().startsWith("/api/stream");   // skip streaming endpoints
    })
    .build()));
```

---

## CompressionOptions Reference

| Option | Default | Description |
|--------|---------|-------------|
| `threshold` | 1024 | Minimum body size in bytes before compressing |
| `level` | 6 | Deflater compression level — 1 = fastest, 9 = smallest output |
| `filter` | null | Custom predicate to skip compression for specific requests |

---

## Encoding Priority

When a client accepts multiple encodings:

```
Accept-Encoding: gzip, deflate  →  uses gzip (preferred)
Accept-Encoding: deflate        →  uses deflate
Accept-Encoding: br             →  no compression (brotli not supported)
(no header)                     →  no compression
```

---

## Note on Streaming

Compression works by buffering the full response body. It does **not** work with:
- `res.write(bytes)` — writes bypass the buffer
- `res.pipe(inputStream)` — streaming bypasses the buffer

For streaming endpoints, skip compression using the `filter` option, or simply avoid using the Compression middleware on those routes.

---

## Recommended Production Setup

```java
app.use(Expressify.logger("dev"));
app.use(Compression.defaults());       // compress all eligible responses
app.use(Expressify.json());
app.use(Expressify.urlencoded());
// ... routes
```
