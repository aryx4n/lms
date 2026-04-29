# Request API

The `req` object is available in every handler and middleware. It gives you access to everything about the incoming HTTP request.

---

## Route & Query Parameters

```java
req.param("id")              // named segment from the path — e.g. /users/:id → "42"
req.params()                 // all named segments as Map<String, String>

req.query("page")            // ?page=2  → "2", null if missing
req.query("page", "1")       // same, but returns "1" if the param is absent
```

---

## Reading the Request Body

### Which method to use?

| Request type | Middleware needed | Use this |
|---|---|---|
| JSON body (`application/json`) | `Expressify.json()` | `req.bodyAs(MyDto.class)` or `req.bodyAs(Map.class)` |
| HTML form — single field | `Expressify.urlencoded()` | `req.body("fieldName")` |
| HTML form — repeated field | `Expressify.urlencoded()` | `req.bodyAll("fieldName")` |
| HTML form — all fields as a map | `Expressify.urlencoded()` | `req.bodyAsForm()` |
| Plain text (`text/plain`, CSV, XML…) | `Expressify.text()` | `req.text()` |
| Binary data (images, PDFs…) | `Expressify.raw()` | `req.rawBytes()` |
| Raw body string (fallback) | none | `req.body()` |

> Do not call `req.body()` to read JSON — it returns the raw text string. Use `req.bodyAs()` instead.

### Raw body string

```java
String raw = req.body();   // full body as plain text
                           // returns "" for multipart/form-data requests
```

### Single form field

```java
String name = req.body("username");   // first value, or null if absent
```

### Repeated form fields (multiple values for same name)

```java
// POST body: color=red&color=blue&color=green
List<String> colors = req.bodyAll("color");   // ["red", "blue", "green"]
req.body("color");                            // "red" — first value only
```

### All form fields as a map

Requires `app.use(Expressify.urlencoded())`.

**Flat mode (default):**
```java
// POST body: name=alice&age=25&tag=java&tag=spring
Map<String, Object> form = req.bodyAsForm();
// → { "name": "alice", "age": "25", "tag": ["java", "spring"] }
//   single value  → String
//   repeated keys → List<Object>
```

**Extended mode (nested bracket notation):**
```java
// Requires: app.use(Expressify.urlencoded(UrlencodedOptions.builder().extended(true).build()))

// POST body: user[name]=alice&user[age]=25&tags[]=java&tags[]=spring
Map<String, Object> form = req.bodyAsForm();
// → { "user": { "name": "alice", "age": "25" }, "tags": ["java", "spring"] }

Map<String, Object> user = (Map<String, Object>) form.get("user");
List<Object>        tags = (List<Object>)         form.get("tags");
```

| Form field | Flat result | Extended result |
|---|---|---|
| `name=alice` | `{ "name": "alice" }` | same |
| `user[name]=alice` | key is literal `"user[name]"` | `{ "user": { "name": "alice" } }` |
| `tags[]=a&tags[]=b` | not parsed | `{ "tags": ["a", "b"] }` |
| `a[b][c]=deep` | not parsed | `{ "a": { "b": { "c": "deep" } } }` |

### Parse JSON body into a class (DTO)

Requires `app.use(Expressify.json())`.

```java
UserDto dto = req.bodyAs(UserDto.class);
// or into an untyped map:
Map<String, Object> raw = req.bodyAs(Map.class);
```

Your DTO needs a no-arg constructor and standard getters/setters for Jackson to work:

```java
public class UserDto {
    private String name;
    private String email;

    public UserDto() {}                                  // required by Jackson

    public String getName()  { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
```

### Extract one top-level field from a JSON body

```java
// Works for both JSON and form bodies
String name = req.body("name");
```

### Check if body is JSON

```java
if (req.isJson()) {
    UserDto dto = req.bodyAs(UserDto.class);
}
```

---

## Headers & Cookies

```java
req.header("Authorization")               // "Bearer xyz..." or null
req.header("Content-Type")                // "application/json"

req.cookie("theme")                        // plain cookie value, or null
req.signedCookie("auth", "my-secret")     // verified signed cookie — null if missing or tampered
```

---

## Request Info

```java
req.method()     // "GET", "POST", "PUT", "DELETE", etc. (always uppercase)
req.path()       // "/api/users/42"
req.ip()         // client IP address, e.g. "127.0.0.1"
req.isJson()     // true if Content-Type is application/json
```

---

## Content Negotiation

Returns the best match from the client's `Accept` header, or `null` if none match.

```java
String type = req.accepts("text/html", "application/json");
// Returns "text/html" if browser, "application/json" if API client
```

---

## File Uploads

Available after Multer middleware runs — see [File Uploads](08-file-uploads.md).

```java
UploadedFile f        = req.file("photo");    // single file — null if not uploaded
List<UploadedFile> fs = req.files("docs");    // all files for that field
List<UploadedFile> all = req.files();          // all files from any field
```

---

## Session

Requires `Expressify.session(...)` middleware — see [Sessions & Cookies](09-sessions-cookies.md).

```java
req.session()                    // full session Map<String, Object>
req.session("userId")            // get a value — null if not set
req.session("userId", 42)        // set a value (any Object)
req.session().clear()            // destroy entire session (logout)
req.session().remove("key")      // remove one key from the session
req.getSessionId()               // the raw session ID string
```

---

## Sharing Data Between Middleware and Routes

Use `req.locals()` to pass computed values from a middleware to a later handler in the same request cycle.

```java
// In a middleware — attach the current user
app.use((req, res, next) -> {
    String token = req.header("Authorization");
    if (token != null && token.startsWith("Bearer ")) {
        User user = tokenService.verify(token.substring(7));
        req.locals().put("currentUser", user);
    }
    next.run();
});

// In a route — read what the middleware attached
app.get("/profile", (req, res) -> {
    User user = (User) req.locals().get("currentUser");
    if (user == null) {
        res.status(401).json(Map.of("error", "Not logged in"));
        return;
    }
    res.json(user);
});
```

---

## Low-Level Access

These are escape hatches for when you need direct access to Undertow internals.

```java
req.getExchange()         // Undertow's HttpServerExchange
req.getAttribute(key)     // read an Undertow attachment / attribute
```

---

## Quick Reference

| Method | Returns | Description |
|--------|---------|-------------|
| `req.param("name")` | `String` | Named URL segment |
| `req.params()` | `Map<String,String>` | All named URL segments |
| `req.query("name")` | `String` | Query string value |
| `req.query("name", "default")` | `String` | Query string with fallback |
| `req.body()` | `String` | Raw body text |
| `req.body("field")` | `String` | Single field from form or JSON |
| `req.bodyAll("field")` | `List<String>` | All values for a repeated field |
| `req.bodyAs(Class)` | `T` | JSON body parsed into a class |
| `req.bodyAsForm()` | `Map<String,Object>` | All form fields as a map |
| `req.text()` | `String` | Plain-text body (after `Expressify.text()`) |
| `req.rawBytes()` | `byte[]` | Binary body (after `Expressify.raw()`) |
| `req.isJson()` | `boolean` | Is Content-Type application/json? |
| `req.header("name")` | `String` | Request header value |
| `req.cookie("name")` | `String` | Cookie value |
| `req.signedCookie("name","secret")` | `String` | Verified signed cookie |
| `req.method()` | `String` | HTTP method (uppercase) |
| `req.path()` | `String` | Request path |
| `req.ip()` | `String` | Client IP address |
| `req.accepts(types...)` | `String` | Best matching Accept type |
| `req.file("field")` | `UploadedFile` | Single uploaded file |
| `req.files("field")` | `List<UploadedFile>` | Multiple uploaded files |
| `req.files()` | `List<UploadedFile>` | All uploaded files |
| `req.session()` | `Map<String,Object>` | Full session map |
| `req.session("key")` | `T` | Session value |
| `req.session("key", value)` | `void` | Set session value |
| `req.getSessionId()` | `String` | Raw session ID |
| `req.locals()` | `Map<String,Object>` | Per-request shared data |
