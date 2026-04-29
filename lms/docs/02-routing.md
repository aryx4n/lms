# Routing

A route matches an HTTP method + a URL path and runs one or more handler functions. Routes are matched in the order they are registered — the first match wins.

## Basic HTTP Methods

```java
app.get("/path",     (req, res) -> { ... });   // GET
app.post("/path",    (req, res) -> { ... });   // POST
app.put("/path",     (req, res) -> { ... });   // PUT
app.delete("/path",  (req, res) -> { ... });   // DELETE
app.patch("/path",   (req, res) -> { ... });   // PATCH
app.options("/path", (req, res) -> { ... });   // OPTIONS
app.all("/path",     (req, res) -> { ... });   // any HTTP method
```

---

## Handler Signatures

You can write handlers with 2 parameters or 3 parameters:

```java
// 2-param handler — simple, Expressify automatically continues the chain
// when your handler returns (unless you already sent a response)
app.get("/hello", (req, res) -> {
    res.send("Hi");
});

// 3-param handler — you control when to continue
app.get("/hello", (req, res, next) -> {
    res.send("Hi");
    // don't call next.run() — response already sent
});

// 3-param with next — pass control to the next handler
app.use((req, res, next) -> {
    System.out.println("Got request: " + req.path());
    next.run();   // MUST call this to continue
});
```

Use 2-param for route handlers (leaf handlers that send a response). Use 3-param for middleware (handlers that do something then continue).

---

## Route Parameters

Put `:name` in the path to capture a variable URL segment.

```java
// GET /users/42
app.get("/users/:id", (req, res) -> {
    String id = req.param("id");   // "42"
    res.json(Map.of("userId", id));
});

// GET /users/5/posts/10
app.get("/users/:userId/posts/:postId", (req, res) -> {
    String userId = req.param("userId");   // "5"
    String postId = req.param("postId");   // "10"
    res.send("User " + userId + ", Post " + postId);
});

// Get all params at once
app.get("/users/:userId/posts/:postId", (req, res) -> {
    Map<String, String> params = req.params();
    // { "userId": "5", "postId": "10" }
    res.json(params);
});
```

---

## Query Parameters

Query parameters come after `?` in the URL.

```java
// GET /search?q=java&page=2&size=10
app.get("/search", (req, res) -> {
    String q    = req.query("q");           // "java"
    String page = req.query("page", "1");   // "2" — "1" is used if missing
    String size = req.query("size", "20");  // "10"
    res.json(Map.of("query", q, "page", page, "size", size));
});
```

---

## Multiple Handlers Per Route

Pass multiple handlers to one route. Each handler must either send a response (to stop) or call `next.run()` (to continue to the next handler).

```java
// Inline middleware + final handler
app.get("/dashboard",
    (req, res, next) -> {
        // Step 1: check if user is logged in
        if (req.session("userId") == null) {
            res.status(401).json(Map.of("error", "Login required"));
            return;        // stop — do NOT call next.run()
        }
        next.run();        // logged in → go to step 2
    },
    (req, res) -> {
        // Step 2: serve the dashboard
        res.json(Map.of("page", "dashboard", "user", req.session("userId")));
    }
);
```

This is how you protect individual routes without writing a separate middleware class. You can chain as many handlers as you need.

---

## Wildcard and Optional Segments

```java
app.get("/files/*",    (req, res) -> res.send("Matches any path under /files/"));
app.get("/ab?cd",      (req, res) -> res.send("Matches /acd or /abcd"));
app.get("/ab(cd)?e",   (req, res) -> res.send("Matches /abe or /abcde"));
```

---

## Route Builder (Fluent API)

Register multiple HTTP methods on the same path without repeating the path string:

```java
app.route("/api/products")
   .get((req, res) -> {
       res.json(productRepo.findAll());
   })
   .post((req, res) -> {
       ProductDto dto = req.bodyAs(ProductDto.class);
       res.status(201).json(productRepo.create(dto));
   });

app.route("/api/products/:id")
   .get((req, res) -> {
       res.json(productRepo.findById(req.param("id")));
   })
   .put((req, res) -> {
       ProductDto dto = req.bodyAs(ProductDto.class);
       res.json(productRepo.update(req.param("id"), dto));
   })
   .delete((req, res) -> {
       productRepo.delete(req.param("id"));
       res.status(204).end();
   });
```

The route builder supports all HTTP methods: `.get()`, `.post()`, `.put()`, `.delete()`, `.patch()`, `.options()`, `.all()`.

---

## Matching Order

Routes match in registration order — **the first match wins**.

```java
// CORRECT — specific route first, parameterized route after
app.get("/users/profile", (req, res) -> res.send("Profile page"));
app.get("/users/:id",     (req, res) -> res.send("User " + req.param("id")));

// WRONG — /:id would match "profile" before the /profile route runs
app.get("/users/:id",     (req, res) -> res.send("User " + req.param("id")));
app.get("/users/profile", (req, res) -> res.send("never reached"));
```

Always put specific routes (`/users/profile`) before parameterized ones (`/users/:id`).

---

## Real-World REST Example

```java
// List all
app.get("/api/users", (req, res) -> {
    res.json(userRepo.findAll());
});

// Get one
app.get("/api/users/:id", (req, res) -> {
    User user = userRepo.findById(req.param("id"));
    if (user == null) throw new NotFoundException("User not found");
    res.json(user);
});

// Create
app.post("/api/users", (req, res) -> {
    UserDto dto = req.bodyAs(UserDto.class);
    User created = userRepo.create(dto);
    res.status(201).json(created);
});

// Update
app.put("/api/users/:id", (req, res) -> {
    UserDto dto = req.bodyAs(UserDto.class);
    User updated = userRepo.update(req.param("id"), dto);
    res.json(updated);
});

// Delete
app.delete("/api/users/:id", (req, res) -> {
    userRepo.delete(req.param("id"));
    res.status(204).end();
});
```

For larger APIs, move these into a `Router` class — see [Modular Routers](13-routers.md).
