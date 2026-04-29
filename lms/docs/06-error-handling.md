# Error Handling

When something goes wrong in a route (bad input, missing record, database failure), you need a way to send the right error response back to the client. Expressify handles this cleanly: throw an exception anywhere in a route or middleware, and Expressify automatically catches it and forwards it to your `app.error()` handler. You don't need try/catch everywhere.

---

## How It Works

1. A route throws an exception (or calls `next.error(e)`).
2. Normal handlers are skipped.
3. Execution jumps to the first `app.error()` handler registered after the point of failure.
4. If no error handler is registered, Expressify sends a default JSON 500 response.

---

## Three Ways to Trigger the Error Handler

### 1. Throw an exception (simplest)

```java
app.get("/users/:id", (req, res) -> {
    int id = Integer.parseInt(req.param("id"));
    User user = userRepo.findById(id);
    if (user == null) throw new RuntimeException("User not found");
    res.json(user);
});
```

Expressify catches the thrown exception and forwards it to your `app.error()` handler automatically.

### 2. Call `next.error(e)` explicitly

Use this when you need to do cleanup before forwarding the error (e.g., closing a resource).

```java
app.get("/users/:id", (req, res, next) -> {
    try {
        User user = userRepo.findById(req.param("id"));
        res.json(user);
    } catch (Exception e) {
        next.error(e);   // forward to the error handler
    }
});
```

### 3. Custom exception classes (recommended for real projects)

Define your own exception types so the error handler can give specific responses.

```java
public class NotFoundException extends RuntimeException {
    public NotFoundException(String msg) { super(msg); }
}

public class ValidationException extends RuntimeException {
    private final String field;
    public ValidationException(String field, String msg) {
        super(msg);
        this.field = field;
    }
    public String getField() { return field; }
}

public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String msg) { super(msg); }
}
```

Throw them anywhere in your routes:

```java
app.get("/products/:id", (req, res) -> {
    Product p = productRepo.findById(req.param("id"));
    if (p == null) throw new NotFoundException("Product not found");
    res.json(p);
});

app.post("/products", (req, res) -> {
    String name = req.body("name");
    if (name == null || name.isBlank())
        throw new ValidationException("name", "Name is required");
    res.status(201).json(productRepo.create(name));
});
```

---

## `app.error()` vs `app.use()`

In Express.js, error handlers are `app.use((err, req, res, next) => {...})`. In Expressify, use `app.error()` instead:

| Express.js | Expressify |
|---|---|
| `app.use((err, req, res, next) => {...})` | `app.error((err, req, res, next) -> {...})` |

---

## Global Error Handler

Register this **last** — after all routes and the 404 catch-all.

```java
app.error((err, req, res, next) -> {
    // Log the error server-side
    System.err.println("Error on " + req.method() + " " + req.path() + ": " + err.getMessage());

    if (err instanceof NotFoundException) {
        res.status(404).json(Map.of("error", err.getMessage()));

    } else if (err instanceof ValidationException ve) {
        res.status(400).json(Map.of(
            "error", ve.getMessage(),
            "field", ve.getField()
        ));

    } else if (err instanceof UnauthorizedException) {
        res.status(401).json(Map.of("error", err.getMessage()));

    } else if (err instanceof MulterException me) {
        res.status(400).json(Map.of(
            "error", me.getMessage(),
            "code",  me.getCode()
        ));

    } else {
        err.printStackTrace();
        res.status(500).json(Map.of("error", "Internal Server Error"));
    }
});
```

---

## 404 Catch-All

Put this after all routes but **before** the error handler. It catches requests that didn't match any route.

```java
app.use((req, res, next) -> {
    res.status(404).json(Map.of("error", "Not found: " + req.path()));
});

// Error handler must come after the 404 catch-all
app.error((err, req, res, next) -> { ... });
```

---

## Full Registration Order

```java
Expressify app = new Expressify();

// 1. Middleware
app.use(Expressify.logger("dev"));
app.use(Expressify.json());
app.use(Expressify.session(...));

// 2. Routes
app.use("/api/users",    userRouter);
app.use("/api/products", productRouter);

// 3. 404 catch-all (after all routes)
app.use((req, res, next) -> {
    res.status(404).json(Map.of("error", "Not found: " + req.path()));
});

// 4. Error handler — MUST be last
app.error((err, req, res, next) -> {
    res.status(500).json(Map.of("error", err.getMessage()));
});

app.listen(3000);
```

---

## MulterException Error Codes

When a file upload fails, the exception carries a `code` string so you can return the right status:

| Code | Meaning |
|---|---|
| `LIMIT_FILE_SIZE` | File exceeded the `maxSize` limit |
| `LIMIT_FILE_COUNT` | Too many files for `array()` |
| `LIMIT_UNEXPECTED_FILE` | File field not in `fields()`, or any file sent with `none()` |

```java
} else if (err instanceof MulterException me) {
    String code = me.getCode();   // "LIMIT_FILE_SIZE", "LIMIT_FILE_COUNT", etc.
    res.status(400).json(Map.of("error", me.getMessage(), "code", code));
}
```

---

## Tips

- **Never call `next.run()` in an error handler.** Once you send a response, the error is handled.
- **Always register exactly one global error handler.** If you register none, errors produce a plain 500 JSON.
- **The error handler must have exactly 4 parameters** — `(err, req, res, next)`. A 3-param function is treated as a regular middleware, not an error handler.
- **Don't expose stack traces in production.** Log them server-side but send a generic message to the client.
