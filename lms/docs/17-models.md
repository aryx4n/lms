# Models

A model is just a plain Java class that represents a piece of data — a User, a Product, an Order. Expressify has no built-in ORM, so models are simple data containers you write yourself. They work with `req.bodyAs()` (Jackson parses incoming JSON into them) and `res.json()` (Jackson serializes them to JSON). This page also covers DTOs, validation, a standard API response wrapper, and pagination.

---

## Basic Model

```java
public class User {
    private int    id;
    private String name;
    private String email;
    private String role;

    // No-arg constructor required by Jackson
    public User() {}

    public User(int id, String name, String email, String role) {
        this.id    = id;
        this.name  = name;
        this.email = email;
        this.role  = role;
    }

    public int    getId()    { return id; }
    public String getName()  { return name; }
    public String getEmail() { return email; }
    public String getRole()  { return role; }

    public void setId(int id)       { this.id    = id; }
    public void setName(String n)   { this.name  = n; }
    public void setEmail(String e)  { this.email = e; }
    public void setRole(String r)   { this.role  = r; }
}
```

---

## DTO (Data Transfer Object)

Use a separate DTO for request bodies. This keeps your internal model separate from what the client sends — useful when the client should not send certain fields (like `id` or `role`).

```java
public class UserDto {
    private String name;
    private String email;
    private String password;

    public UserDto() {}   // required by Jackson

    public String getName()     { return name; }
    public String getEmail()    { return email; }
    public String getPassword() { return password; }

    public void setName(String n)     { this.name     = n; }
    public void setEmail(String e)    { this.email    = e; }
    public void setPassword(String p) { this.password = p; }
}
```

Use it in a route:

```java
app.post("/api/users", (req, res) -> {
    UserDto dto = req.bodyAs(UserDto.class);
    // dto.getName(), dto.getEmail(), dto.getPassword()
    User created = userRepo.create(dto);
    res.status(201).json(created);
});
```

---

## Model with Validation

Add a `validate()` method to check data before using it. Throw `ValidationException` — it reaches your global error handler automatically.

```java
public class ProductDto {
    private String name;
    private double price;
    private int    stock;

    public void validate() {
        if (name == null || name.isBlank())
            throw new ValidationException("name", "Name is required");
        if (price < 0)
            throw new ValidationException("price", "Price must be non-negative");
        if (stock < 0)
            throw new ValidationException("stock", "Stock must be non-negative");
    }

    public String getName()  { return name; }
    public double getPrice() { return price; }
    public int    getStock() { return stock; }

    public void setName(String n)  { this.name  = n; }
    public void setPrice(double p) { this.price = p; }
    public void setStock(int s)    { this.stock = s; }
}
```

Use it in a route:

```java
app.post("/api/products", (req, res) -> {
    ProductDto dto = req.bodyAs(ProductDto.class);
    dto.validate();   // throws ValidationException if invalid — caught by app.error()
    Product created = productRepo.create(dto);
    res.status(201).json(created);
});
```

---

## Standard API Response Envelope

Wrap all your API responses in a consistent shape so clients always know what to expect:

```java
public class ApiResponse<T> {
    private final boolean success;
    private final T       data;
    private final String  message;

    private ApiResponse(boolean success, T data, String message) {
        this.success = success;
        this.data    = data;
        this.message = message;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, null, message);
    }

    public boolean isSuccess() { return success; }
    public T       getData()   { return data; }
    public String  getMessage(){ return message; }
}
```

Usage:

```java
res.json(ApiResponse.ok(user));
res.status(201).json(ApiResponse.ok(created, "User created"));
res.status(404).json(ApiResponse.error("User not found"));
```

The client always receives the same shape:

```json
{ "success": true, "data": { ... }, "message": null }
{ "success": false, "data": null, "message": "User not found" }
```

---

## Pagination

Return paginated lists with metadata so the client knows how many pages there are:

```java
public class Page<T> {
    private final List<T> items;
    private final int     page;
    private final int     pageSize;
    private final long    total;

    public Page(List<T> items, int page, int pageSize, long total) {
        this.items    = items;
        this.page     = page;
        this.pageSize = pageSize;
        this.total    = total;
    }

    public List<T> getItems()      { return items; }
    public int     getPage()       { return page; }
    public int     getPageSize()   { return pageSize; }
    public long    getTotal()      { return total; }
    public int     getTotalPages() { return (int) Math.ceil((double) total / pageSize); }
    public boolean hasNext()       { return page < getTotalPages(); }
    public boolean hasPrevious()   { return page > 1; }
}
```

In a route:

```java
app.get("/api/users", (req, res) -> {
    int page     = Integer.parseInt(req.query("page",     "1"));
    int pageSize = Integer.parseInt(req.query("pageSize", "20"));

    Page<User> result = userRepo.findAll(page, pageSize);
    res.json(result);
});
```

Response:

```json
{
  "items": [...],
  "page": 1,
  "pageSize": 20,
  "total": 150,
  "totalPages": 8,
  "hasNext": true,
  "hasPrevious": false
}
```

---

## Recommended Package Layout

```
com/example/
    model/
        User.java
        Product.java
        Order.java
    dto/
        UserDto.java
        ProductDto.java
        LoginDto.java
        RegisterDto.java
    repository/
        UserRepository.java        ← database access (JDBC, JPA, etc.)
        ProductRepository.java
    controller/
        UserController.java
        ProductController.java
    routes/
        UserRouter.java
        ProductRouter.java
    Main.java
```

Keep models in `model/`, request/response shapes in `dto/`, and database code in `repository/`.
