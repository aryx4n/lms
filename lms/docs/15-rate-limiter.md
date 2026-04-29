# Rate Limiting

Without rate limiting, a single user (or bot) can hammer your API with thousands of requests per second — overloading your server or brute-forcing a login endpoint. Rate limiting caps how many requests a client can make in a given time window. When the limit is hit, they get a `429 Too Many Requests` response and have to wait.

Expressify's `RateLimiter` mirrors the [express-rate-limit](https://github.com/express-rate-limit/express-rate-limit) package.

---

## Import

```java
import io.github.dhruvrawatdev.expressify.middleware.RateLimiter;
import io.github.dhruvrawatdev.expressify.middleware.RateLimiterOptions;
```

---

## Basic Usage

```java
// 100 requests per 15 minutes per IP address
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(15 * 60 * 1000)   // 15 minutes in milliseconds
    .max(100)
    .build()));
```

When the limit is exceeded, the client gets:

```
HTTP 429 Too Many Requests
{ "error": "Too many requests, please try again later." }
```

---

## Apply Only to API Routes

```java
// Stricter limit for everything under /api
app.use("/api", RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)   // 1 minute
    .max(30)
    .build()));
```

---

## Per-Route Rate Limiting

Apply different limits to different endpoints:

```java
// Login endpoint — very strict to prevent brute force
RateLimiter loginLimiter = RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(15 * 60 * 1000)   // 15 minutes
    .max(5)
    .message("Too many login attempts. Please try again in 15 minutes.")
    .build());

app.post("/api/auth/login", loginLimiter, authHandler);

// Upload endpoint — less strict
RateLimiter uploadLimiter = RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(10)
    .build());

app.post("/api/upload", uploadLimiter, uploadHandler);
```

---

## Standard Rate-Limit Headers

By default, `standardHeaders` is `true`. This sends RFC-compliant `RateLimit` and `RateLimit-Policy` headers that clients can read to know their current limit status.

```java
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(60)
    .standardHeaders(true)    // sends RateLimit, RateLimit-Policy headers (RFC 6585) — default
    .legacyHeaders(true)      // also sends X-RateLimit-Limit, X-RateLimit-Remaining, etc. — default
    .build()));
```

Response headers sent to the client:

```
X-RateLimit-Limit: 60
X-RateLimit-Remaining: 47
X-RateLimit-Reset: 1713382200
RateLimit: limit=60, remaining=47
RateLimit-Policy: 60;w=60
```

---

## Custom Key (User-Based, Not IP-Based)

By default, the limiter keys by client IP. Change the key to anything — for example, the logged-in user ID:

```java
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(100)
    .keyGenerator(req -> {
        // Rate limit by user ID when logged in, fall back to IP for anonymous
        Integer userId = req.session("userId");
        return userId != null ? "user:" + userId : req.ip();
    })
    .build()));
```

---

## Skip Certain Requests

```java
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(100)
    .skip(req -> req.ip().equals("127.0.0.1"))   // skip localhost (health checks, etc.)
    .build()));
```

---

## Don't Count Successful or Failed Requests

```java
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(100)
    .skipSuccessfulRequests(true)   // 2xx responses don't count against the limit
    .skipFailedRequests(false)      // 4xx/5xx responses still count (default)
    .build()));
```

---

## Custom Response When Limit Exceeded

```java
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(100)
    .statusCode(429)
    .message("Rate limit exceeded. Please slow down.")
    .onLimitReached((req, res, opts) -> {
        System.out.println("Rate limit hit by: " + req.ip() + " on " + req.path());
    })
    .build()));
```

---

## Custom Store (Redis, Database)

By default, rate limit counts are stored in memory (lost on server restart, not shared across instances). For distributed deployments, implement `RateLimitStore`:

```java
import io.github.dhruvrawatdev.expressify.middleware.RateLimitStore;

public class RedisRateLimitStore implements RateLimitStore {

    @Override
    public int increment(String key, long windowMs) {
        // increment the counter for this key in Redis
        // set TTL to windowMs if key is new
        return redisClient.incr(key);
    }

    @Override
    public void decrement(String key) {
        redisClient.decr(key);
    }

    @Override
    public void reset(String key) {
        redisClient.del(key);
    }

    @Override
    public void resetAll() {
        // clear all rate limit keys (e.g. keys matching "ratelimit:*")
    }
}

// Use it:
app.use(RateLimiter.configure(RateLimiterOptions.builder()
    .windowMs(60_000)
    .max(100)
    .store(new RedisRateLimitStore())
    .build()));
```

---

## RateLimiterOptions Reference

| Option | Default | Description |
|--------|---------|-------------|
| `windowMs` | 60000 | Time window in milliseconds |
| `max` | 100 | Max requests per window per key |
| `message` | "Too many requests..." | Body of the 429 response |
| `statusCode` | 429 | HTTP status code when limited |
| `standardHeaders` | true | Send RFC 6585 `RateLimit` headers |
| `legacyHeaders` | true | Send `X-RateLimit-*` headers |
| `keyGenerator` | client IP | Function to derive the rate-limit key |
| `skip` | null | Predicate to skip rate limiting entirely |
| `skipSuccessfulRequests` | false | Don't count 2xx responses |
| `skipFailedRequests` | false | Don't count 4xx/5xx responses |
| `onLimitReached` | null | Callback when a client is rate-limited |
| `store` | in-memory | Custom store implementation |
