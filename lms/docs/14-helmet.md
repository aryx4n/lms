# Security Headers (Helmet)

By default, web servers send no security headers, leaving browsers exposed to attacks like XSS, clickjacking, and content sniffing. Helmet fixes this by adding a set of well-known security headers to every response — one line of code, significant protection.

It mirrors the [helmet](https://helmetjs.github.io/) npm package.

---

## Import

```java
import io.github.dhruvrawatdev.expressify.middleware.Helmet;
import io.github.dhruvrawatdev.expressify.middleware.HelmetOptions;
```

Register Helmet **before** your routes:

```java
app.use(Helmet.defaults());
```

---

## What `Helmet.defaults()` Sets

| Header | Value | What it prevents |
|--------|-------|-----------------|
| `Content-Security-Policy` | Restrictive defaults | XSS, script injection |
| `Cross-Origin-Embedder-Policy` | `require-corp` | Cross-origin data leaks |
| `Cross-Origin-Opener-Policy` | `same-origin` | Cross-origin window access |
| `Cross-Origin-Resource-Policy` | `same-origin` | Cross-origin resource reads |
| `X-Content-Type-Options` | `nosniff` | MIME-type sniffing attacks |
| `X-Frame-Options` | `SAMEORIGIN` | Clickjacking |
| `X-DNS-Prefetch-Control` | `off` | DNS prefetch privacy leakage |
| `Strict-Transport-Security` | `max-age=15552000` | Forces HTTPS for 180 days |
| `X-Download-Options` | `noopen` | IE8 file-open exploit |
| `Referrer-Policy` | `no-referrer` | Referrer header leakage |
| `X-XSS-Protection` | `0` | Disabled — modern browsers don't need this and it can be exploited |
| `Origin-Agent-Cluster` | `?1` | Origin isolation |
| `X-Permitted-Cross-Domain-Policies` | `none` | Adobe cross-domain access |

---

## Custom Configuration

```java
app.use(Helmet.configure(HelmetOptions.builder()
    .frameguard("DENY")              // X-Frame-Options: DENY (stricter — blocks all framing)
    .hsts(true)                      // enable HSTS
    .hstsMaxAge(31536000)            // 1 year in seconds
    .hstsIncludeSubDomains(true)     // apply HSTS to subdomains too
    .hstsPreload(true)               // add to browser preload list
    .contentSecurityPolicy(true)     // enable CSP
    .noSniff(true)                   // X-Content-Type-Options: nosniff
    .referrerPolicy("strict-origin") // Referrer-Policy
    .hidePoweredBy(true)             // removes X-Powered-By header
    .build()));
```

---

## Custom Content Security Policy (CSP)

If your app loads scripts, styles, or images from external domains, you need to whitelist them:

```java
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

Map<String, List<String>> csp = new LinkedHashMap<>();
csp.put("default-src", List.of("'self'"));
csp.put("script-src",  List.of("'self'", "https://cdn.jsdelivr.net"));
csp.put("style-src",   List.of("'self'", "https://fonts.googleapis.com", "'unsafe-inline'"));
csp.put("img-src",     List.of("'self'", "data:", "https:"));
csp.put("font-src",    List.of("'self'", "https://fonts.gstatic.com"));
csp.put("object-src",  List.of("'none'"));
csp.put("connect-src", List.of("'self'", "https://api.myapp.com"));

app.use(Helmet.configure(HelmetOptions.builder()
    .contentSecurityPolicy(true)
    .contentSecurityPolicyDirectives(csp)
    .build()));
```

---

## Disabling Specific Headers for Development

Some headers (like HSTS and CSP) can block your local development workflow:

```java
app.use(Helmet.configure(HelmetOptions.builder()
    .hsts(false)                    // disable HSTS — HTTPS is not required locally
    .contentSecurityPolicy(false)   // disable CSP — so CDN scripts aren't blocked
    .build()));
```

---

## Recommended: Dev vs Production

```java
boolean isProd = "production".equals(System.getenv("ENV"));

if (isProd) {
    app.use(Helmet.defaults());   // full protection in production
} else {
    app.use(Helmet.configure(HelmetOptions.builder()
        .contentSecurityPolicy(false)   // relaxed for local development
        .hsts(false)                    // no HSTS in dev (you're on HTTP)
        .build()));
}
```

---

## Why These Headers Matter

- **CSP** prevents attackers from injecting malicious scripts into your pages.
- **X-Frame-Options** prevents your site from being embedded in an `<iframe>` on another site (clickjacking).
- **HSTS** tells browsers to always use HTTPS, even if the user types `http://`.
- **X-Content-Type-Options: nosniff** prevents browsers from guessing the content type, which can lead to XSS.
- **Referrer-Policy** controls how much information is sent in the `Referer` header, protecting user privacy.
