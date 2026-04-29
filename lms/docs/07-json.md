# JSON

Expressify uses **Jackson** (v3.x) for JSON serialization and deserialization. Jackson turns Java objects into JSON strings and parses JSON strings back into Java objects.

---

## Setup

Register the JSON middleware before any route that reads a JSON body:

```java
app.use(Expressify.json());
```

You only need this once, globally. Without it, `req.bodyAs()` will not work.

---

## Parsing Incoming JSON

### Into a typed DTO class

```java
app.post("/users", (req, res) -> {
    UserDto dto = req.bodyAs(UserDto.class);
    System.out.println(dto.getName());   // e.g. "Alice"
    res.status(201).json(Map.of("id", 1, "name", dto.getName()));
});
```

Your DTO needs a no-arg constructor and standard getters/setters:

```java
public class UserDto {
    private String name;
    private String email;
    private int age;

    public UserDto() {}   // required by Jackson

    public String getName()       { return name; }
    public void setName(String n) { this.name = n; }

    public String getEmail()       { return email; }
    public void setEmail(String e) { this.email = e; }

    public int getAge()          { return age; }
    public void setAge(int age)  { this.age = age; }
}
```

### Into an untyped map

Use this when you don't have a DTO and want raw access to the fields:

```java
app.post("/raw", (req, res) -> {
    Map<String, Object> body = req.bodyAs(Map.class);
    String name = (String) body.get("name");
    int age = ((Number) body.get("age")).intValue();   // JSON numbers come as Number
    res.json(body);
});
```

### Single top-level field

```java
app.post("/update", (req, res) -> {
    // Works for JSON bodies — extracts one top-level key by name
    String name = req.body("name");
    res.json(Map.of("updated", name));
});
```

### Check if body is JSON

```java
if (req.isJson()) {
    UserDto dto = req.bodyAs(UserDto.class);
}
```

---

## Sending JSON Responses

```java
// Map or any object
res.json(Map.of("status", "ok", "code", 200));

// List
res.json(List.of(user1, user2, user3));

// POJO — Jackson serializes using getters automatically
User user = userRepo.findById(id);
res.json(user);

// With a specific status code
res.status(201).json(Map.of("id", newId));
res.status(404).json(Map.of("error", "Not found"));
res.status(200).json(Map.of("page", 1, "total", 50, "data", users));
```

---

## Common REST Patterns

```java
// List all
app.get("/api/products", (req, res) -> {
    List<Product> products = productRepo.findAll();
    res.json(Map.of("count", products.size(), "data", products));
});

// Get one
app.get("/api/products/:id", (req, res) -> {
    Product p = productRepo.findById(req.param("id"));
    if (p == null) throw new NotFoundException("Product not found");
    res.json(p);
});

// Create
app.post("/api/products", (req, res) -> {
    ProductDto dto = req.bodyAs(ProductDto.class);
    Product created = productRepo.create(dto);
    res.status(201).json(created);
});

// Update
app.put("/api/products/:id", (req, res) -> {
    ProductDto dto = req.bodyAs(ProductDto.class);
    Product updated = productRepo.update(req.param("id"), dto);
    res.json(updated);
});

// Delete
app.delete("/api/products/:id", (req, res) -> {
    productRepo.delete(req.param("id"));
    res.status(204).end();   // 204 = No Content — standard for DELETE
});
```

---

## Notes

- If the JSON body is malformed, `req.bodyAs()` throws a `RuntimeException` which reaches your `app.error()` handler automatically.
- `Content-Type: application/json` must be set on the request for `req.isJson()` to return `true`.
- `req.body("field")` works on JSON bodies too — it extracts one top-level key by name.
- Arrays, nested objects, and all primitive types serialize correctly without any extra configuration.
