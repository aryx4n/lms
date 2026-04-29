# File Uploads

Expressify includes a complete Multer-style file upload system with disk storage, memory storage, file filters, size limits, and field-level count limits.

---

## Key Rule

Multer middleware must be passed **directly inside the route**, not via `app.use()`:

```java
// CORRECT
app.post("/upload", upload.single("photo"), handler);

// WRONG — this will not work correctly
app.use(upload.single("photo"));
```

---

## Imports

```java
import io.github.dhruvrawatdev.expressify.middleware.Multer;
import io.github.dhruvrawatdev.expressify.middleware.MultipartOptions;
import io.github.dhruvrawatdev.expressify.middleware.MulterException;
import io.github.dhruvrawatdev.expressify.model.UploadedFile;
import java.util.List;
```

---

## Storage Engines

### Disk Storage — saves files to a folder on disk

```java
Multer upload = Multer.diskStorage(MultipartOptions.builder()
    .destination("uploads/")                      // folder to save files — must exist
    .filename((req, file) ->
        System.currentTimeMillis() + "-" + file.getOriginalName())  // custom filename
    .build());
```

Create the folder before starting the server (Expressify throws `IOException` if it doesn't exist):

```java
new java.io.File("uploads").mkdirs();
```

### Memory Storage — keeps file in RAM as a byte array

Use this when you need to process the file (resize an image, upload to S3) without saving to disk first.

```java
Multer memUpload = Multer.memoryStorage(MultipartOptions.builder()
    .maxSize(2 * 1024 * 1024)    // 2 MB limit
    .build());
```

Access the raw bytes:

```java
byte[] bytes = req.file("photo").getBuffer();
```

---

## Upload Modes

### `single()` — one file from one field

```java
app.post("/upload/photo",
    upload.single("photo"),          // field name must match the HTML form input name
    (req, res) -> {
        UploadedFile file = req.file("photo");
        if (file == null) {
            res.status(400).json(Map.of("error", "No file uploaded"));
            return;
        }
        res.json(Map.of(
            "filename", file.getFilename(),
            "size",     file.getSize()
        ));
    }
);
```

### `array()` — multiple files from the same field

```java
// Accept up to 5 files from the "documents" field
app.post("/upload/docs",
    upload.array("documents", 5),
    (req, res) -> {
        List<UploadedFile> files = req.files("documents");
        res.json(Map.of("count", files.size()));
    }
);
```

Sending more files than the max throws `MulterException` with code `LIMIT_FILE_COUNT`.

### `fields()` — files from multiple different fields

```java
app.post("/upload/profile",
    upload.fields(
        Multer.field("avatar",    1),    // max 1 file from "avatar"
        Multer.field("documents", 5)     // max 5 files from "documents"
    ),
    (req, res) -> {
        UploadedFile avatar     = req.file("avatar");
        List<UploadedFile> docs = req.files("documents");

        res.json(Map.of(
            "avatar", avatar != null ? avatar.getFilename() : null,
            "docs",   docs.size()
        ));
    }
);
```

### `none()` — form data only, no files allowed

```java
app.post("/metadata",
    upload.none(),
    (req, res) -> {
        String title = req.body("title");
        res.json(Map.of("title", title));
    }
);
```

If any file is included, Expressify throws `MulterException` with code `LIMIT_UNEXPECTED_FILE`.

### `any()` — accept all files from any field

```java
app.post("/upload/any",
    upload.any(),
    (req, res) -> {
        List<UploadedFile> allFiles = req.files();   // all files regardless of field name
        res.json(Map.of("count", allFiles.size()));
    }
);
```

---

## File Filtering

### By MIME type — shorthand

```java
Multer upload = Multer.diskStorage(MultipartOptions.builder()
    .destination("uploads/")
    .filename((req, file) -> System.currentTimeMillis() + "-" + file.getOriginalName())
    .allowedTypes("image/jpeg", "image/png", "image/gif", "application/pdf")
    .build());
```

Files with a non-matching MIME type are automatically rejected with a `MulterException`.

### Custom `fileFilter` — full control

Use when you need logic beyond just MIME type matching.

```java
Multer upload = Multer.diskStorage(MultipartOptions.builder()
    .destination("uploads/")
    .filename((req, file) -> System.currentTimeMillis() + "-" + file.getOriginalName())
    .fileFilter((req, file, cb) -> {
        if (file.getMimetype().startsWith("image/")) {
            cb.accept(true);     // allow the file
        } else {
            cb.reject(new MulterException("Only image files are allowed"));   // reject it
        }
    })
    .build());
```

`fileFilter` takes priority over `allowedTypes` when both are set.

---

## File Size Limit

```java
Multer upload = Multer.diskStorage(MultipartOptions.builder()
    .destination("uploads/")
    .maxSize(5 * 1024 * 1024)    // 5 MB max per file
    .build());
```

Exceeding the limit throws `MulterException` with code `LIMIT_FILE_SIZE`.

---

## Accessing Uploaded File Info

```java
UploadedFile f = req.file("photo");

f.getFieldName()      // "photo"            — HTML form field name
f.getOriginalName()   // "vacation.jpg"     — original filename from client
f.getMimetype()       // "image/jpeg"       — MIME type
f.getSize()           // 204800             — size in bytes
f.getEncoding()       // "7bit"

// Disk storage only — throws IllegalStateException if memory-stored:
f.getFilename()       // "1713381600000-vacation.jpg"      — stored filename on disk
f.getDestination()    // "uploads/"                        — destination folder
f.getPath()           // "uploads/1713381600000-vacation.jpg"  — full path

// Memory storage only — throws IllegalStateException if disk-stored:
f.getBuffer()         // byte[] — raw file bytes
```

For multiple files: `req.files("photos")` returns `List<UploadedFile>`.

---

## HTML Form Setup

Your HTML form **must** use `enctype="multipart/form-data"`:

```html
<form action="/upload/photo" method="POST" enctype="multipart/form-data">
    <input type="file" name="photo">
    <button type="submit">Upload</button>
</form>
```

The `name` attribute must exactly match what you pass to `upload.single("photo")`.

---

## Handling Upload Errors

```java
app.error((err, req, res, next) -> {
    if (err instanceof MulterException me) {
        res.status(400).json(Map.of(
            "error", me.getMessage(),
            "code",  me.getCode()
        ));
        return;
    }
    res.status(500).json(Map.of("error", "Internal Server Error"));
});
```

### MulterException Error Codes

| Code | Meaning |
|---|---|
| `LIMIT_FILE_SIZE` | File exceeded `maxSize` |
| `LIMIT_FILE_COUNT` | Too many files in `array()` |
| `LIMIT_UNEXPECTED_FILE` | Unexpected field, or file sent with `none()` |
| `LIMIT_FIELD_KEY` | Field name too long |
| `LIMIT_FIELD_VALUE` | Field value too long |
| `LIMIT_FIELD_COUNT` | Too many non-file fields |
| `LIMIT_PART_COUNT` | Too many parts in the multipart body |

---

## Complete Example

```java
// Create upload folder
new java.io.File("uploads/avatars").mkdirs();

// Configure Multer
Multer upload = Multer.diskStorage(MultipartOptions.builder()
    .destination("uploads/avatars/")
    .filename((req, file) -> System.currentTimeMillis() + "-" + file.getOriginalName())
    .allowedTypes("image/jpeg", "image/png", "image/webp")
    .maxSize(2 * 1024 * 1024)   // 2 MB
    .build());

// Route
app.post("/api/users/:id/avatar",
    upload.single("avatar"),
    (req, res) -> {
        UploadedFile file = req.file("avatar");
        if (file == null) {
            res.status(400).json(Map.of("error", "No file uploaded"));
            return;
        }
        res.json(Map.of(
            "filename", file.getFilename(),
            "size",     file.getSize(),
            "path",     "/uploads/avatars/" + file.getFilename()
        ));
    }
);

// Serve uploaded files publicly
app.use("/uploads", Expressify.static_("uploads"));

// Handle upload errors
app.error((err, req, res, next) -> {
    if (err instanceof MulterException me) {
        res.status(400).json(Map.of("error", me.getMessage(), "code", me.getCode()));
    } else {
        res.status(500).json(Map.of("error", "Internal Server Error"));
    }
});
```
