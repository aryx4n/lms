# Static Files

Use this when you want Expressify to serve files like HTML, CSS, JavaScript, images, and fonts directly from a folder — without writing a route for each file. Any file you put in the folder is automatically available at the matching URL.

---

## Basic Usage

```java
app.use(Expressify.static_("src/main/resources/public"));
```

The folder path is relative to where you run `mvn exec:java` (the project root). The folder must exist before the server starts.

Files in that folder are automatically served at the root URL:

```
src/main/resources/public/
    index.html     →  GET /index.html
    style.css      →  GET /style.css
    logo.png       →  GET /logo.png
    js/app.js      →  GET /js/app.js
    fonts/font.woff2  →  GET /fonts/font.woff2
```

---

## Mount at a URL Prefix

```java
app.use("/assets", Expressify.static_("src/main/resources/static"));
```

```
src/main/resources/static/
    logo.png    →  GET /assets/logo.png
    app.js      →  GET /assets/app.js
```

---

## With Options

```java
import io.github.dhruvrawatdev.expressify.middleware.StaticOptions;

app.use(Expressify.static_("public", StaticOptions.builder()
    .maxAge(86400)         // browser cache TTL in seconds (1 day)
    .index("index.html")   // file to serve when a directory is requested (e.g. GET /)
    .dotfiles("ignore")    // "ignore" | "allow" | "deny"
    .build()));
```

### StaticOptions Reference

| Option | Default | Description |
|--------|---------|-------------|
| `maxAge` | 0 | `Cache-Control: max-age` in seconds. 0 = no caching. |
| `index` | "index.html" | File to serve for directory requests |
| `dotfiles` | "ignore" | How to handle files starting with `.` (e.g. `.env`, `.gitignore`) |

### Dotfiles behavior

- `"ignore"` — dotfiles are skipped, next middleware runs (returns 404)
- `"deny"` — dotfiles return 403 Forbidden
- `"allow"` — dotfiles are served normally

---

## Serving Uploaded Files

After users upload files via Multer, make them publicly accessible:

```java
new java.io.File("uploads").mkdirs();               // create the folder
app.use("/uploads", Expressify.static_("uploads")); // serve it
```

Now `GET /uploads/1713381600000-photo.jpg` serves the uploaded file.

---

## Recommended Folder Layout

```
src/main/resources/
    public/
        index.html          ← served as GET /
        css/
            style.css       ← served as GET /css/style.css
        js/
            app.js
        images/
            logo.png
    templates/              ← template engine files — NOT served as static
        home.html
```

---

## How It Works

- Only `GET` and `HEAD` requests are served. Other methods fall through to the next middleware.
- Path traversal (`../`) is blocked automatically — no directory escape is possible.
- MIME types are detected automatically from the file extension.
- `Last-Modified` and `If-Modified-Since` headers are handled — browsers get a `304 Not Modified` response when their cached version is still fresh.

---

## Production Caching

For production, set a long `maxAge` so browsers cache static assets:

```java
app.use(Expressify.static_("public", StaticOptions.builder()
    .maxAge(365 * 24 * 3600)   // 1 year — standard for versioned assets
    .build()));
```

If you use content-hashed filenames (like `app.abc123.js`), a 1-year cache is safe because the filename changes whenever the content changes.
