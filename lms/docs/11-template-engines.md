# Template Engines

A template engine lets you render server-side HTML pages by filling a template file with data from your Java code. Use this for traditional web apps, admin panels, email generation, or any case where the server builds the HTML.

Expressify includes four template engines out of the box. You pick one.

---

## Setup

Tell Expressify which engine to use and where to find template files. Call `app.set()` before any route that calls `res.render()`:

```java
app.set("view engine", "thymeleaf");              // thymeleaf | pebble | jte | freemarker
app.set("views", "src/main/resources/templates"); // folder where template files live
```

Create that folder if it doesn't exist:

```
src/main/resources/
    templates/
        home.html       ← your template files go here
```

---

## Rendering a Template

```java
// No model data
app.get("/about", (req, res) -> res.render("about"));

// With model data
app.get("/home", (req, res) -> {
    Map<String, Object> model = new HashMap<>();
    model.put("username", "Alice");
    model.put("items", List.of("Task 1", "Task 2", "Task 3"));
    res.render("home", model);   // references the template WITHOUT extension
});

// Override the engine for this one render
app.get("/invoice", (req, res) -> {
    res.render("invoice", model, "freemarker");
});
```

Template names are always referenced **without the file extension** — the engine appends the right one automatically.

---

## Thymeleaf

**File extension:** `.html`  
**Setup:** `app.set("view engine", "thymeleaf")`

Thymeleaf uses special `th:*` attributes in HTML. The template looks like valid static HTML even before rendering — great for designers.

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head><title>Home</title></head>
<body>
  <h1 th:text="'Welcome, ' + ${username}">Welcome</h1>

  <ul>
    <li th:each="item : ${items}" th:text="${item}">Item</li>
  </ul>

  <p th:if="${items.size() > 0}">You have items!</p>
  <p th:unless="${items.size() > 0}">No items yet.</p>

  <a th:href="@{/logout}">Logout</a>
</body>
</html>
```

Common Thymeleaf attributes:

| Attribute | Purpose |
|-----------|---------|
| `th:text="${expr}"` | Set text content |
| `th:each="item : ${list}"` | Loop |
| `th:if="${condition}"` | Conditional show |
| `th:unless="${condition}"` | Conditional hide |
| `th:href="@{/path}"` | URL in links |
| `th:src="@{/img/logo.png}"` | URL in src attributes |
| `th:value="${expr}"` | Input value |

---

## Pebble

**File extension:** `.pebble`  
**Setup:** `app.set("view engine", "pebble")`

Pebble uses `{{ }}` and `{% %}` tags, similar to Python's Jinja2. Easy to learn if you know Django or Nunjucks.

```html
<!DOCTYPE html>
<html>
<body>
  <h1>Welcome, {{ username }}</h1>

  <ul>
  {% for item in items %}
    <li>{{ item }}</li>
  {% endfor %}
  </ul>

  {% if items | length > 0 %}
    <p>You have {{ items | length }} item(s).</p>
  {% else %}
    <p>No items yet.</p>
  {% endif %}
</body>
</html>
```

Common Pebble syntax:

| Syntax | Purpose |
|--------|---------|
| `{{ variable }}` | Output a variable |
| `{% for item in list %}...{% endfor %}` | Loop |
| `{% if condition %}...{% endif %}` | Conditional |
| `{{ value \| upper }}` | Filter (uppercase) |
| `{{ list \| length }}` | Filter (length) |

---

## JTE (Java Template Engine)

**File extension:** `.jte`  
**Setup:** `app.set("view engine", "jte")`

JTE compiles templates to Java bytecode — the fastest of the four engines. Variables are type-checked at compile time, so typos are caught early.

```
@import java.util.List
@param String username
@param List<String> items

<!DOCTYPE html>
<html>
<body>
  <h1>Welcome, ${username}</h1>

  <ul>
  @for(String item : items)
    <li>${item}</li>
  @endfor
  </ul>

  @if(!items.isEmpty())
    <p>You have ${items.size()} item(s).</p>
  @endif
</body>
</html>
```

JTE requires a JDK at runtime (not just a JRE). This is available when running via Maven or with a full JDK installation.

---

## FreeMarker

**File extension:** `.ftl`  
**Setup:** `app.set("view engine", "freemarker")`

FreeMarker is a mature, feature-rich engine with extensive documentation and many built-in functions.

```html
<!DOCTYPE html>
<html>
<body>
  <h1>Welcome, ${username}</h1>

  <ul>
  <#list items as item>
    <li>${item}</li>
  </#list>
  </ul>

  <#if items?size &gt; 0>
    <p>You have ${items?size} item(s).</p>
  <#else>
    <p>No items yet.</p>
  </#if>
</body>
</html>
```

---

## Passing Data to Templates

Any Java object can be passed in the model map:

```java
Map<String, Object> model = new HashMap<>();
model.put("user",     userObject);       // POJO — access as user.name in templates
model.put("products", productList);      // List — iterate with each/for
model.put("count",    42);              // int
model.put("loggedIn", true);            // boolean — use in conditionals
model.put("title",    "My App");        // String

res.render("dashboard", model);
```

---

## Folder Structure

```
src/main/resources/
    templates/
        home.html           ← Thymeleaf template
        about.html
        admin/
            dashboard.html  ← render as "admin/dashboard"
        emails/
            welcome.ftl     ← FreeMarker email template
```

Subfolders work — use the relative path without extension:

```java
res.render("admin/dashboard", model);
res.render("emails/welcome", emailData, "freemarker");
```

---

## Choosing an Engine

| Engine | File extension | Syntax style | Best for |
|--------|---------------|--------------|---------|
| Thymeleaf | `.html` | HTML attributes (`th:text`) | Natural HTML, most online resources |
| Pebble | `.pebble` | `{{ }}` / `{% %}` (Jinja2-like) | Familiar from Python/Django |
| JTE | `.jte` | `${expr}` / `@for` | Best performance, type-safe |
| FreeMarker | `.ftl` | `${expr}` / `<#list>` | Feature-rich, lots of built-in functions |

**Recommendation:** Use Thymeleaf for most projects (most tutorials and examples online). Use Pebble if you prefer Jinja2-style syntax.
