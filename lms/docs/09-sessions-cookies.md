# Sessions & Cookies

Sessions and cookies are the two main ways to remember a user between requests — for example, keeping someone logged in. This page covers both.

- **Sessions** — data stored on the server. The client gets a small signed cookie containing only the session ID. Safe for storing sensitive things like user IDs and roles.
- **Cookies** — data stored in the browser. Sent with every request. Good for lightweight preferences like theme or language.

---

## Sessions

Sessions let you store data per user across multiple requests — login state, shopping cart, preferences, etc. Expressify stores session data on the server and gives the client a signed cookie containing only the session ID. The data never leaves your server.

### Setup

Register session middleware **before** any route that reads or writes session data:

```java
import io.github.dhruvrawatdev.expressify.middleware.SessionOptions;

app.use(Expressify.session(SessionOptions.builder()
    .secret("your-long-secret-key-change-in-production")   // required — signs the session ID cookie
    .maxAge(24 * 3600)    // session lifetime in seconds (1 day)
    .httpOnly(true)       // cookie is not readable by JavaScript
    .sameSite("Lax")      // CSRF protection
    .secure(false)        // set true in production (requires HTTPS)
    .build()));
```

Sessions expire automatically after `maxAge` seconds of **inactivity** (the timer resets on each request).

### Writing Session Data

```java
app.post("/login", (req, res) -> {
    String email    = req.body("email");
    String password = req.body("password");

    User user = userService.authenticate(email, password);
    if (user == null) {
        res.status(401).json(Map.of("error", "Invalid credentials"));
        return;
    }

    // Store values in the session
    req.session("userId",   user.getId());
    req.session("username", user.getName());
    req.session("role",     user.getRole());

    res.json(Map.of("message", "Logged in"));
});
```

### Reading Session Data

```java
app.get("/profile", (req, res) -> {
    Integer userId = req.session("userId");   // null if not logged in
    if (userId == null) {
        res.status(401).json(Map.of("error", "Please log in"));
        return;
    }
    User user = userService.findById(userId);
    res.json(user);
});
```

### Checking Login — Reusable Middleware

```java
public static RouteHandler requireLogin() {
    return (req, res, next) -> {
        if (req.session("userId") == null) {
            res.status(401).json(Map.of("error", "Login required"));
            return;   // stop — do not call next.run()
        }
        next.run();
    };
}

// Use on individual routes
app.get("/dashboard", requireLogin(), (req, res) -> res.send("Welcome"));
app.get("/settings",  requireLogin(), (req, res) -> res.send("Settings"));
```

### Logout

```java
app.post("/logout", (req, res) -> {
    req.session().clear();   // removes all session data and invalidates the cookie
    res.json(Map.of("message", "Logged out"));
});
```

### All Session Methods

```java
req.session()                    // full session Map<String, Object> — mutations persist
req.session("key")               // get a typed value — null if not set
req.session("key", value)        // set a value (any Object)
req.session().clear()            // destroy entire session
req.session().remove("key")      // remove one key without destroying the session
req.getSessionId()               // the raw session ID string
```

### SessionOptions Reference

| Option | Default | Description |
|--------|---------|-------------|
| `secret` | required | Key used to sign the session ID cookie |
| `maxAge` | 86400 | Session lifetime in seconds (resets on each request) |
| `httpOnly` | true | Block JavaScript from reading the cookie |
| `secure` | false | HTTPS only — set true in production |
| `sameSite` | "Lax" | CSRF protection: "Strict", "Lax", or "None" |
| `cookieName` | "connect.sid" | Name of the session cookie |

---

## Cookies

Cookies are small pieces of data stored in the browser and sent with every request. Undertow parses incoming cookies automatically — `req.cookie()` always works, no special middleware needed.

### Reading Cookies

```java
String theme = req.cookie("theme");     // null if cookie doesn't exist
String lang  = req.cookie("language");
```

### Setting Cookies

```java
import io.github.dhruvrawatdev.expressify.middleware.CookieOptions;

// Simple — expires when the browser closes (session cookie)
res.cookie("theme", "dark");

// With options
res.cookie("theme", "dark", CookieOptions.builder()
    .maxAge(30 * 24 * 3600)   // 30 days in seconds
    .path("/")                // available for all paths
    .httpOnly(false)          // JavaScript can read it (ok for UI preferences)
    .secure(false)            // set true in production (HTTPS only)
    .sameSite("Lax")
    .build());
```

### Signed Cookies (Tamper-Proof)

A signed cookie has an HMAC-SHA256 signature attached. If anyone changes the cookie value in their browser, the signature check fails and `signedCookie()` returns `null`.

```java
// Setting a signed cookie
res.cookie("userId", String.valueOf(user.getId()), CookieOptions.builder()
    .signed(true)
    .secret("your-signing-secret")
    .httpOnly(true)
    .maxAge(7 * 24 * 3600)
    .build());

// Reading and verifying a signed cookie
String userId = req.signedCookie("userId", "your-signing-secret");
if (userId == null) {
    res.status(401).send("Cookie missing or was tampered with");
    return;
}
```

### Removing Cookies

```java
res.clearCookie("theme");
res.clearCookie("userId");
```

### CookieOptions Reference

| Option | Type | Default | Description |
|--------|------|---------|-------------|
| `maxAge` | int | -1 | Lifetime in seconds. -1 means expires when browser closes. |
| `httpOnly` | boolean | false | Block JavaScript from reading the cookie |
| `secure` | boolean | false | HTTPS only — set true in production |
| `path` | String | "/" | URL path where cookie is sent |
| `domain` | String | null | Domain scope |
| `sameSite` | String | null | "Strict", "Lax", or "None" |
| `signed` | boolean | false | Enable HMAC-SHA256 signing |
| `secret` | String | null | Required when `signed=true` |

---

## Sessions vs Cookies

| | Session | Cookie |
|---|---|---|
| Where data lives | Server (Expressify's memory) | Client (browser) |
| Sent on every request | Only session ID (small) | Full cookie value |
| Tamper-proof | Yes — client only has the ID | Only if signed |
| Survives server restart | No — sessions are in-memory | Yes |
| Max size | Unlimited | ~4 KB |
| Use for | Login state, user data | Preferences, lightweight flags |

Use sessions for sensitive data (who is logged in). Use cookies for lightweight preferences (theme, language).
