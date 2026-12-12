# SHAva

**SHAva** is a lightweight web framework for Java. The HTTP core is built entirely on the JDK's built-in `com.sun.net.httpserver` library and brings an annotation-driven, Express.js-style developer experience to plain Java — controllers, dynamic routing, middleware ("filters"), static file serving, and query/body parsing. On top of that sits an annotation-driven **model layer (the M in MVC)**: a mini-ORM with ActiveRecord-style models, a fluent query builder, an automatic schema builder, and first-class SQLite support.

If you can compile Java, you can run a SHAva app.

---

## Table of Contents

- [Features](#features)
- [Quick Start](#quick-start)
- [How It Works](#how-it-works)
- [Usage Guide](#usage-guide)
  - [Defining a Controller](#defining-a-controller)
  - [Routing](#routing)
  - [Request](#request)
  - [Response](#response)
  - [Filters (Middleware)](#filters-middleware)
  - [Static Files](#static-files)
  - [The Model Layer](#the-model-layer)
    - [Defining a Model](#defining-a-model)
    - [Persisting: save, delete, find](#persisting-save-delete-find)
    - [The Query Builder](#the-query-builder)
    - [The Schema Builder](#the-schema-builder)
    - [Raw SQL with Database](#raw-sql-with-database)
    - [Wiring it up](#wiring-it-up)
- [Demo Application](#demo-application)
- [Project Structure](#project-structure)
- [Architecture](#architecture)
- [Design Principles](#design-principles)
- [Roadmap](#roadmap)
- [Requirements](#requirements)

---

## Features

**HTTP framework**

- **Annotation-based routing** — `@Controller`, `@Get`, `@Post`, `@Put`, `@Delete`, `@Patch`, `@Options`
- **Dynamic path parameters** — define routes like `/:id` and read them via `req.getPathParam("id")`
- **Wildcard routes** — use `*` in a path to match anything after it
- **Filter / middleware pipeline** — class-level and method-level `@Use` filters, executed as an "onion" chain that can short-circuit requests
- **Rich `Request` object** — headers, cookies, query params, and form-encoded body params, all null-safe with convenience lookups
- **Fluent `Response` object** — `Response.html()`, `.json()`, `.text()`, `.redirect()`, `.error()` static factories plus chainable setters
- **JSON support via Gson** — `req.jsonBody()` parses request bodies, `Response.json(anyObject)` serializes responses with proper escaping
- **Static file serving** — automatic fallback to the `public/` directory with correct MIME types, cache headers, and directory-traversal protection

**Model / data layer**

- **ActiveRecord-style models** — extend `Model<T>` and get `save()`, `delete()`, `find()`, and `query()` for free
- **Convention over configuration** — `createdAt` maps to `created_at`, class `Note` maps to table `note`; override with `@Table` / `@Id` annotations
- **Fluent query builder** — `where`, `whereIn`, `whereNull`, `orderBy`, `limit`/`offset`, with terminal `get()`, `first()`, `count()`, `exists()`, `delete()`
- **Automatic row mapping** — `Mapper.row(...)` hydrates objects from `ResultSet`s, including SQLite's `0/1` → boolean conversion
- **Schema builder** — define tables in Java (`t.string("title").notNull()`), no SQL migration files
- **Injection-safe by design** — values are always bound via `PreparedStatement`; identifiers and operators are whitelisted/validated
- **Form binding** — `Mapper.bind(...)` hydrates a model from form params, with `@Required` validation and `@Id` protection
- **SQLite out of the box** — any JDBC `DataSource` works; the demo ships with `sqlite-jdbc`

---

## Quick Start

### 1. Clone and run the demo

```bash
git clone <your-repo-url> shava && cd shava
./run_demo.sh
```

`run_demo.sh` runs Maven (`mvn -q install`, then the demo), which builds the framework and demo modules, resolves the SQLite JDBC driver, creates `demo/shava.db` on first boot, seeds two demo users with a feed of posts, and starts the server on port **3000**.

### 2. Open the app

> The build is **multi-module**: `framework/` is the publishable library (`com.framework:shava`), `demo/` is the SHAvaBook application. `run_demo.sh` builds both and runs the demo from `demo/` so its `views/`, `public/` and `shava.db` resolve there.

```
http://localhost:3000
```

Log in with a seeded demo user (**omar** / **password123** or **george** / **password123**) or register a new account.

Try these flows from the demo:

| URL | What it demonstrates |
|---|---|
| `GET /` | Welcome page; redirects to `/feed` when logged in |
| `GET /login` | Login page with a registration form |
| `POST /login` | Session cookie auth; wrong credentials redirect back with an error banner |
| `POST /register` | Creates a `User` through the model layer |
| `POST /logout` | Destroys the session and expires the cookie |
| `GET /feed` | `AuthFilter` + query builder → posts rendered by **`views/feed.shava`** with `PostCard`/`Comment` components |
| `POST /feed` | `Mapper.bind` + `@Required` → `post.save()` inserts with an auto-increment id |
| `POST /posts/:id/comments` | Form-bound `Comment` model |
| `POST /posts/:id/vote` | JSON body via `req.jsonBody()`; toggleable like/dislike (like → dislike → off) |
| `DELETE /posts/:id` | Cascading delete via `Query.delete()`, triggered by `fetch()` in `app.js` |
| `GET /css/style.css` | Static file served from `public/` |

### 3. Build your own app

Add the framework dependency (once published, this resolves from Maven Central; today it resolves from `mvn install` in this repo):

```xml
<dependency>
    <groupId>com.framework</groupId>
    <artifactId>shava</artifactId>
    <version>0.1.0</version>
</dependency>
```

```java
import com.framework.data.Database;
import com.framework.data.Model;
import com.framework.http.Server;
import org.sqlite.SQLiteDataSource;

public class Main {
    public static void main(String[] args) throws Exception {
        Database db = new Database(newDataSource());
        Model.use(db);                       // one-time database setup

        Server server = new Server(3000);
        server.registerControllers(MyController.class);
        server.start();
    }
}
```

---

## How It Works

A request flows through SHAva in a fixed pipeline:

```
HTTP request
   │
   ▼
Server (com.sun.net.httpserver HttpExchange wrapper)
   │  parses path, method, headers, cookies, query params,
   │  and application/x-www-form-urlencoded body into Request
   ▼
RouteRegistry.dispatch(req)
   │  1. regex-match route by method + path,
   │     extract path params into the Request
   │  2. build a fresh FilterChain for the matched route
   ▼
FilterChain (filters in registered order, then controller)
   │  LoggingFilter → AuthFilter → ... → controller method
   ▼
Controller method receives Request, returns Response
   │  (controllers may talk to the model layer, see below)
   ▼
Server serialises Response (status, headers, body) back to the client
   │
   ▼  (no route matched?)
StaticFileHandler (GET only) — serves from public/ or 403/404
```

Key behaviors:

- **Reflection-based registration.** `RouteRegistry.register()` only accepts classes annotated with `@Controller`. It instantiates the controller once with its default constructor, reads the base path, combines class-level + method-level `@Use` filters, and compiles each route path into a cached regex `Pattern`.
- **Path parameters as capture groups.** `:param` tokens become `([^/]+)` groups; the parameter names are stored alongside the pattern so they can be extracted per-request (e.g., `/notes/42` → `{"id": "42"}`).
- **Ordered matching.** Routes are matched in registration order, so define specific routes before wildcard ones.
- **Filter short-circuiting.** A filter may call `chain.next(req)` to continue the pipeline or return its own `Response` to stop immediately (see `AuthFilter`'s redirect to `/login`).
- **Static fallback.** Only when no annotated route matches a `GET` does `RouteRegistry` fall back to `StaticFileHandler`, and only then does it produce a 404 if nothing is found.

---

## Usage Guide

### Defining a Controller

Controllers are plain classes annotated with `@Controller`. The annotation value is the base path prefix (defaults to `""`). Every route handler takes a single `Request` parameter and returns either `Response` (preferred) or `String` (automatically wrapped as an HTML response).

```java
@Controller("/notes")
@Use(LoggingFilter.class)          // applies to every route in this controller
public class NoteController {

    @Get("/")
    public Response index(Request req) {
        return Response.html("<h1>All Notes</h1>");
    }

    @Get("/:id")
    public Response show(Request req) {
        String id = req.getPathParam("id");
        return Response.json("{\"noteId\": \"" + id + "\"}");
    }

    @Post("/")
    public Response create(Request req) {
        String title = req.getBodyParam("title");
        // ... persist the note ...
        return Response.redirect("/notes");
    }

    @Get("/protected")
    @Use(AuthFilter.class)         // applies only to this route
    public Response protectedEndpoint(Request req) {
        return Response.html("<h1>Secret Vault</h1>");
    }
}
```

Registration happens on the server:

```java
server.registerControllers(NoteController.class, UserController.class);
```

### Routing

SHAva supports all primary HTTP verbs (each annotation is a zero-argument value annotation):

| Annotation | HTTP method |
|---|---|
| `@Get` | `GET` |
| `@Post` | `POST` |
| `@Put` | `PUT` |
| `@Delete` | `DELETE` |
| `@Patch` | `PATCH` |
| `@Options` | `OPTIONS` |

Path syntax (a `@Controller("/notes")` prefix is joined and normalized with each method path):

| Route | Matches | Notes |
|---|---|---|
| `@Get("/")` | `/notes` | trailing slash is trimmed |
| `@Get("/:id")` | `/notes/42` | `req.getPathParam("id")` → `"42"` |
| `@Get("/*")` | `/notes/anything/at/all` | `*` becomes `.*` in the regex |

Order matters: routes are evaluated in the order they were registered, so put `@Get("/protected")` above `@Get("/:id")` if their textual parts could collide.

### Request

`com.framework.http.Request` aggregates everything the server parsed, with null-defense so maps are never `null`:

```java
req.getPath()            // "/notes/42"
req.getMethod()          // "GET" (uppercased)

// Full maps
req.getHeaders()         // Map<String, String>
req.getCookies()         // Map<String, String> (parsed from the Cookie header)
req.getPathParams()      // populated by RouteRegistry after matching
req.getQueryParams()     // parsed from ?k=v&k2=v2
req.getBodyParams()      // parsed from urlencoded form bodies

// Single-key convenience lookups
req.getHeader("User-Agent")
req.getCookie("session")
req.getPathParam("id")
req.getQueryParam("q")
req.getBodyParam("title")
req.param("id")          // Express-style: path param -> query param -> body param

// Chainable mutators for filters to enrich the request
req.setHeader("X-Custom", "value").setCookie("k", "v");
```

Form bodies are parsed as `application/x-www-form-urlencoded` (`key=value&key2=value2`). JSON request bodies are available via `req.jsonBody()` (parsed with Gson, returns `null` for form requests or malformed JSON); see the [Roadmap](#roadmap) for multipart plans.

### Response

`com.framework.http.Response` uses a fluent style plus static factories:

```java
// Static factories
Response.html("<h1>Hi</h1>")     // text/html; charset=UTF-8
Response.json(Map.of("a", 1))    // application/json (serialized by Gson, escaped)
Response.json("{\"a\": 1}")      // raw string, same content type
Response.text("OK")              // text/plain; charset=UTF-8
Response.redirect("/notes")      // 302 + Location header
Response.error(404, "Not Found"); // minimal HTML error page

// Fluent building
Response res = new Response()
    .setStatusCode(201)
    .setHeader("Content-Type", "application/json")   // Content-Type is just a header
    .setHeader("Set-Cookie", "session=abc123; Path=/; HttpOnly")
    .setBody("{\"created\": true}");   // String or byte[] overload

// Cookie helpers (Set-Cookie builder)
Response.redirect("/notes").setCookie("session", token, "Path=/; HttpOnly");
Response.redirect("/login").setCookie("session", "", "Path=/; Max-Age=0");
```

The response has exactly one source of truth for headers: the `headers` map. `setContentType(...)` / `getContentType()` are convenience views over it (`Content-Type` is a header like any other), so filters reading `getHeaders()` see the complete picture — including the content type the server will send.

Returning a `String` from a controller also works — the framework wraps it with `Response.html(...)`. Any other return type results in a 500 (`Unsupported Controller Return Type`), and a controller exception is caught and converted to a 500 error response — it will not crash the server.

### Filters (Middleware)

Filters implement `com.framework.routing.Filter` (`Response doFilter(Request, FilterChain)`) and are attached with the `@Use` annotation, which accepts an array of filter classes:

- `@Use` on the **class**: runs before every route of that controller.
- `@Use` on a **method**: runs after class filters, only for that route.

Within a filter you have two options:

```java
public class AuthFilter implements Filter {
    @Override
    public Response doFilter(Request req, FilterChain chain) {
        if (Session.userId(req) != null) {     // logged in (cookie-based session)
            return chain.next(req);            // continue down the pipeline
        }
        return Response.redirect("/login");    // short-circuit: controller never runs
    }
}
```

A "cross-cutting" filter like `LoggingFilter` wraps the rest of the chain and can observe (or modify) both the incoming request and the outgoing response:

```java
public class LoggingFilter implements Filter {
    @Override
    public Response doFilter(Request req, FilterChain chain) {
        long start = System.currentTimeMillis();
        Response res = chain.next(req);
        System.out.println("<-- [" + res.getStatusCode() + "] in "
            + (System.currentTimeMillis() - start) + "ms");
        return res;
    }
}
```

Filters are instantiated per-controller-registration via their default constructor and shared across requests — keep them stateless or synchronize accordingly.

### Static Files

Any `GET` that matches no route is resolved against the `public/` directory relative to the working directory:

```
public/
├── css/style.css   →  GET /css/style.css   (text/css, Cache-Control: max-age=3600)
└── js/app.js       →  GET /js/app.js       (text/javascript)
```

- MIME types are set from the file extension (css, js, html, png, jpg, gif, svg, ico, json, woff2; unknown → `application/octet-stream`).
- **Directory-traversal protection**: paths are normalized and must remain inside `public/`; escape attempts return **403 Access Denied**.
- If the file doesn't exist, the handler returns `null` and the registry issues the standard **404**.

### The Model Layer

The model layer (`com.framework.data`) is a mini-ORM: you write plain Java classes, annotate them, and the framework generates all SQL. It is built from a few cooperating pieces:

| Class | Role |
|---|---|
| `Model<T>` | Base class; static + instance convenience methods |
| `EntityMeta` | Cached reflection metadata per model class (table name, id, columns) |
| `Mapper` | Turns data into model objects: `row()` (ResultSet → object), `bind()` (form params → object, `@Required`) |
| `Query<T>` | Fluent query builder |
| `Database` | JDBC wrapper: execute, insert, query, plus ORM operations |
| `Schema` (+ nested `TableBuilder`, `Column`) | Fluent `CREATE TABLE` builder |
| `NamingUtils` | `camelCase` → `snake_case` conversion + identifier validation |
| `@Table`, `@Id` | Optional annotations (`com.framework.annotations.data`) |

Data flow:

```
Controller
   │  Model.query(Note.class)...get()   /   note.save()
   ▼
Query / Model ──► Database ──► JDBC DataSource (SQLite)
   │                                 │  PreparedStatement + ResultSet
   ▼                                 ▼
EntityMeta (cached reflection)   Mapper (row → object)
```

#### Defining a Model

```java
import com.framework.annotations.data.Id;
import com.framework.annotations.data.Table;
import com.framework.data.Model;

@Table("notes")                     // optional: defaults to snake_case class name
public class Note extends Model<Note> {

    @Id                             // marks the primary key (auto-increment by default)
    private int id;
    private int userId;
    private String title;
    private String body;
    private String createdAt;

    public Note() {}                // required: used by Mapper to hydrate rows
}
```

Rules and conventions:

- Every field maps to a column with the same name in `snake_case`: `userId` → `user_id`, `createdAt` → `created_at`. No per-column annotations needed.
- Exactly one field must be annotated with `@Id`. With `autoIncrement = true` (the default), the database generates the key and it is written back into the object after insert.
- `static` and `transient` fields are ignored.
- Fields may be `private` — the layer reads/writes them via reflection (`setAccessible(true)`).
- The class name maps to a table by snake-casing it (`Note` → `note`); use `@Table("notes")` when the class name doesn't match the table (e.g. singular/plural or reserved words like `User` → `users`).

#### Persisting: save, delete, find

```java
Note note = new Note(userId, "Shopping list", "Milk, eggs", LocalDateTime.now().toString());
note.save();                        // id is null/0 → INSERT; generated id written back
note.setTitle("Shopping list v2");
note.save();                        // id set → UPDATE ... WHERE id = ?

note.delete();                      // DELETE WHERE id = ? (throws if the id is unset)

// Static helpers
Optional<Note> n = Model.find(Note.class, 1);
Query<Note> q   = Model.query(Note.class);
```

#### The Query Builder

Chain methods accumulate conditions; nothing hits the database until a terminal method is called:

```java
List<Note> notes = Model.query(Note.class)
    .where("userId", userId)                        // shorthand for "="
    .where("title", "LIKE", "%draft%")              // explicit operator
    .whereIn("status", List.of("OPEN", "NEW"))
    .whereNotNull("createdAt")
    .orderByDesc("id")
    .limit(10)
    .get();                                         // List<Note>

Optional<Note> first = Model.query(Note.class).where("id", 1).first();
long count           = Model.query(Note.class).where("userId", userId).count();
boolean exists       = Model.query(Note.class).where("username", "alice").exists();
int rowsDeleted      = Model.query(Note.class).where("archived", true).delete();
```

Supported operators: `=`, `!=`, `<>`, `<`, `<=`, `>`, `>=`, `LIKE` (anything else throws). Column names are snake-cased and validated against `^[a-zA-Z_][a-zA-Z0-9_]*$`, so identifiers cannot be used for SQL injection; values are always bound as `?` parameters.

#### Form Binding with Mapper

`Mapper.bind(...)` takes a map of form params (e.g. `req.getBodyParams()`) and hydrates a model instance. Field names are snake-cased the same way, so a `<input name="title">` fills the `title` field automatically.

```java
try {
    Note note = Mapper.bind(Note.class, req.getBodyParams()); // @Required fields are validated
    note.save();
} catch (Mapper.BindException e) {
    return Response.redirect("/notes"); // missing/blank required field or bad number format
}
```

- Fields annotated `@Required` throw `Mapper.BindException` when the param is missing or blank.
- Values are coerced to the field type (`String`, `int`, `long`, `double`, `boolean`); unparseable values throw `Mapper.BindException`.
- `@Id` fields are never bound from a form — the primary key can't be injected from request data.

#### The Schema Builder

Define tables in Java instead of SQL files. Column definitions are snake-cased exactly like model fields, so `Schema` and the ORM agree on names automatically:

```java
Schema schema = new Schema(db);

schema.createTableIfNotExists("notes", t -> {
    t.id();                                          // id INTEGER PRIMARY KEY AUTOINCREMENT
    t.integer("userId").notNull();                   // user_id INTEGER NOT NULL
    t.string("title").notNull().unique();            // title VARCHAR(255) NOT NULL UNIQUE
    t.text("body");                                  // body TEXT
    t.bool("archived").defaultValue(false);          // archived BOOLEAN DEFAULT 0
    t.timestamp("createdAt");                        // created_at TIMESTAMP
});

schema.dropTableIfExists("temp");
```

Column types: `id`, `integer`, `longInteger`, `string`, `text`, `bool`, `doubleNumber`, `timestamp`, plus `foreignKey(column, refTable, refColumn)`. Column modifiers: `.notNull()`, `.unique()`, `.defaultValue(value)`.

> **Consistency rule:** `Schema` snake-cases table/column names, and the ORM snake-cases class/field names — so `t.string("title")` + field `title` always line up. But a class named `Note` maps to table `note`, while you may create table `notes`; add `@Table("notes")` to the model (as the demo does) so both sides use the same name.

#### Raw SQL with Database

When you need full control, drop below the ORM:

```java
Database db = ...;   // injected or obtained via Model.use()

db.execute("UPDATE notes SET title = ? WHERE id = ?", "Hi", 1);

List<Note> notes = db.query("SELECT * FROM notes WHERE user_id = ?", Note.class, userId);
Optional<Note> one = db.queryOne("SELECT * FROM notes WHERE id = ?", Note.class, id);
long newId = db.insertAndReturnId("INSERT INTO notes (title) VALUES (?)", "Auto id");
```

`Database.RowMapper<T>` is the functional interface (`T map(ResultSet rs)`) used by `query`; when you pass a `Class<T>` instead, rows are hydrated automatically via `Mapper.row(...)`.

All `SQLException`s are wrapped into an unchecked `DatabaseException` with the offending SQL attached, and connections are opened/closed per call via try-with-resources — `Database` never holds a connection.

#### Wiring it up

```java
SQLiteDataSource dataSource = new SQLiteDataSource();
dataSource.setUrl("jdbc:sqlite:shava.db");     // file created next to pom.xml
Database db = new Database(dataSource);

Model.use(db);                                 // sets the app-wide default database
createTables(db);                              // Schema.createTableIfNotExists(...)
```

Any `javax.sql.DataSource` works (HikariCP, pgJDBC, MySQL...) — the layer is written against plain JDBC. Note that SQLite-specific behavior like `getGeneratedKeys()` requires a driver that supports it, which `sqlite-jdbc` does.

---

## The View Layer (.shava)

`.shava` is SHAva's template language — React-style interpolation with EJS-style logic and Python-style indentation. Files live in `views/`; a pipeline of **Lexer → Parser → Emitter** compiles them to HTML.

```shava
---
title: "My Notes"          # front matter (pages only) becomes the <head>
css:
    "/css/style.css"
---

h1(class: "title") "Hello " ${user}   # one line = a nesting chain: h1 contains the text

for note in notes                     # same indentation = siblings, deeper = children
    NoteCard(note)                    # Capitalized = component file lookup (views/components/NoteCard.shava)

if user
    a(href: "/logout") "Logout"
else
    a(href: "/login") "Login"
```

- **`${path}`** is interpolated from the render context and **HTML-escaped by default**.
- **Components** are `.shava` files with a `(param, ...)` header and no front matter; calls bind arguments positionally. Component names with spaces are a compile error.
- **All compile errors are reported at once** (`file:line:col` + a caret snippet of the offending line), not one fix at a time.
- Controllers render with `Response.shava("notes.shava", Map.of("notes", notes))`; template compile failures return a 500 page listing every error.

### The build tool (React + Vite mode)

```bash
cd demo
mvn compile exec:java -Dmain.class=com.framework.view.ShavaBuild -Dexec.args="views dist"
```

Pages (no param header) compile to static `.html` in `dist/`; components are only pulled in through references.

### VSCode syntax highlighting

Install the bundled TextMate grammar as an unpacked extension:

```bash
cp -r vscode-shava ~/.vscode/extensions/shava-syntax-0.1.0
```

Then reload VSCode (`Developer: Reload Window`) — `.shava` files get element/tag, attribute, string, `${...}` and keyword highlighting. (Alternatively, open `vscode-shava/` in VSCode and press F5.)


## Demo Application

`src/main/java/com/demo` is a complete self-contained example: **SHAvaBook**, a tiny Facebook-style feed — text posts, comments, toggleable like/dislike votes.

- `Main.java` — creates the SQLite `Database`, calls `Model.use(db)`, creates the `users`, `posts`, `comments` and `votes` tables via `Schema`, seeds two demo users with a lively feed, and boots the server on port **3000**.
- `models/User.java`, `Post.java`, `Comment.java`, `Vote.java`, `VoteTally.java` — model-layer classes (the M).
- `auth/Session.java` — tiny in-memory session store: cookie token → user id.
- `controllers/AuthController.java` — login, registration, logout (passwords are plain text **for demo purposes only**).
- `controllers/FeedController.java` — the feed; every route is behind `AuthFilter`; builds view-model maps that `views/feed.shava` renders. Shows the raw-SQL escape hatch (`Model.db().query(...)` with a `RowMapper` lambda) for vote tallies.
- `controllers/PostController.java` — comments, toggleable votes (JSON bodies via `req.jsonBody()`), cascading post deletion.
- `utils/Logging.java` — Morgan-style colored request logger (`GET /feed 200 4.13 ms - 1.2kb`).
- `util/Html.java` — HTML escaping + timestamp formatting helpers.
- `filters/AuthFilter.java` — session guard; redirects to `/login`.
- `views/feed.shava` + `views/components/PostCard.shava`, `Comment.shava` — the V in MVC (see [The View Layer](#the-view-layer-shava)).
- `public/` — stylesheet (`style.css`) and script (`app.js`: votes and deletion via `fetch`).

Console output looks like:

```
Seeded demo users: omar / password123, george / password123
Server started on http://localhost:3000
GET /feed 200 4 ms - 5.3kb
POST /feed 302 6 ms - 0b
```

---

## Project Structure

```
SHAva/
├── pom.xml                               # parent build: framework + demo modules
├── run_demo.sh                           # mvn -q install, then run the demo from demo/
├── docs/                                 # proposal, UML diagrams, .shava examples
│   ├── PROPOSAL.md
│   ├── UML.md
│   └── example.shava
├── vscode-shava/                         # VSCode syntax highlighting for .shava
├── framework/                            # ← com.framework:shava — the publishable library
│   ├── pom.xml                           # library metadata (license, scm, devs) + Gson dep
│   └── src/main/java/com/framework/
│       ├── annotations/
│       │   ├── http/                     # @Controller, @Get, @Post, @Put,
│       │   │                             #   @Delete, @Patch, @Options, @Use
│       │   └── data/                     # @Table, @Id
│       ├── data/                         # ← the model layer (the M)
│       │   ├── Model.java                # ActiveRecord-style base class
│       │   ├── Query.java                # fluent query builder
│       │   ├── Database.java             # JDBC wrapper + ORM operations
│       │   ├── EntityMeta.java           # cached per-class reflection metadata
│       │   ├── Mapper.java               # rows/form params → objects (+ BindException)
│       │   ├── SaveHook.java             # optional beforeSave/afterSave callbacks
│       │   ├── Schema.java               # CREATE TABLE builder (+ Column, TableBuilder)
│       │   ├── NamingUtils.java          # camelCase→snake_case + identifier checks
│       │   └── DatabaseException.java
│       ├── filters/
│       │   └── Logging.java              # Morgan-style built-in request logger
│       ├── http/
│       │   ├── Server.java               # HttpServer wrapper: parse → dispatch → write
│       │   ├── Request.java              # null-safe request data + accessors
│       │   ├── Response.java             # fluent response builder + factories
│       │   └── Sessions.java             # framework-level cookie sessions
│       ├── routing/
│       │   ├── RouteRegistry.java        # reflection scan, path regex, dispatch
│       │   ├── Route.java                # method + pattern + handler + filters
│       │   ├── Filter.java               # middleware interface
│       │   ├── FilterChain.java          # sequential filter execution → controller
│       │   └── StaticFileHandler.java
│       └── view/                         # ← the .shava template language (the V)
│           ├── Lexer.java                # indentation-based scanner
│           ├── Parser.java               # tokens → AST (Ast.java)
│           ├── Emitter.java              # AST + context → HTML (escaped)
│           ├── ViewEngine.java           # file loading + component lookup
│           ├── ErrorList.java            # all-at-once error reporting
│           └── ShavaBuild.java           # .shava → static HTML CLI
└── demo/                                 # ← SHAvaBook, the demo application (not published)
    ├── pom.xml                           # depends on com.framework:shava
    ├── src/main/java/com/demo/
    │   ├── Main.java                     # DB setup, Model.use, Schema, seed, server
    │   ├── models/                       # User, Post, Comment, Vote, VoteTally
    │   ├── controllers/                  # Index, Auth, Feed, Post, Api controllers
    │   ├── filters/AuthFilter.java
    │   └── util/Html.java
    ├── views/                            # .shava pages + components/
    └── public/                           # css/style.css, js/app.js
```

---

## License

Apache License 2.0 — see [LICENSE](LICENSE). Copyright 2026 Omar Afifi and George Onsy.

---

## Architecture

```
┌─────────────────────────┐
│        Server           │  com.framework.http
│  (HttpExchange façade)  │  parses Request / writes Response
└───────────┬─────────────┘
            │ dispatch(Request)
┌───────────▼─────────────┐
│     RouteRegistry       │  com.framework.routing
│  route list + matcher   │
└───────────┬─────────────┘
            │ FilterChain
   ┌────────┴────────┐
   │ Filter(0..n)    │
   └────────┬────────┘
            │ next(Request) — reflection invoke
   ┌────────▼────────┐
   │  Controller     │  user code returning Response
   └────────┬────────┘
            │ Model.query(...).get() / entity.save()
   ┌────────▼─────────┐
   │ Model layer      │  com.framework.data
   │ Query · Database │  SQL generation + binding
   │ EntityMeta cache │  reflection metadata (once per class)
   │ Mapper          │  ResultSet rows → model objects
   └────────┬─────────┘
            │ JDBC
   ┌────────▼─────────┐
   │ DataSource       │  SQLite (or any JDBC driver)
   └──────────────────┘
```

- **Server** is intentionally the only class touching `com.sun.net.httpserver`; everything else is plain Java, which keeps the core testable and portable.
- **RouteRegistry** owns registration and dispatch; **Route** is an immutable record of a single endpoint; **FilterChain** is created fresh per request so filter state (its position index) is request-specific.
- **StaticFileHandler** is deliberately a fallback — explicit annotated routes always win over files.
- **The model layer is metadata-driven**: `EntityMeta` scans each model class once and caches the result in a `ConcurrentHashMap`; `Mapper` reuses that same metadata for hydration and form binding, so per-query reflection cost is amortized to almost nothing.
- **`Database` borrows a connection per call** and always closes it; the layer holds no connection state, which makes it safe for the server's thread pool.

## Design Principles

1. **Lean dependency core**: the JDK's built-in HTTP server powers the web layer; the only libraries are tools doing a real job — the SQLite JDBC driver, SLF4J, and Gson for JSON.
2. **Convention over configuration**: `public/` for assets, base-path prefixing, automatic 404s, `String` → HTML, and `camelCase` fields → `snake_case` columns.
3. **Fail loud at registration/startup, fail soft at runtime**: a bad controller, filter, or model (missing `@Id`, no no-arg constructor, unsafe identifier) throws immediately; a controller crash becomes a 500 response so the server survives.
4. **Injection-safe by construction**: values are always `PreparedStatement` parameters; identifiers and SQL operators are whitelisted.
5. **Null-defense and immutability** at the HTTP boundary: `Request` and `Response` never expose null maps or null bodies.
6. **Middleware as first-class objects**: everything (auth, logging, CORS) goes through the same `Filter` SPI — there are no special hooks.

---

## Roadmap

- [x] Static asset serving from `public/`
- [x] `@Put`, `@Delete`, `@Patch`, `@Options` routing
- [x] Model layer: `Model`, `Query`, `Database`, `Mapper`, `EntityMeta`
- [x] Schema builder (`Schema` / `TableBuilder` / `Column`)
- [x] SQLite support (`sqlite-jdbc`) + demo app with login
- [x] Cookie-based sessions (in-memory, demo-level)
- [ ] `multipart/form-data` + file upload parsing (binary bodies)
- [ ] Configurable custom 404 / 500 handlers (`setNotFoundHandler`, `setErrorHandler`)
- [ ] Framework-level session manager (cookie helpers are done: `Response.setCookie(...)`)
- [ ] Thread-pool / virtual-thread configuration on the underlying `HttpServer`
- [ ] Built-in CORS + preflight (OPTIONS) handling
- [x] JSON support via Gson: `req.jsonBody()` + `Response.json(Object)` serialization
- [x] `.shava` templating language (the V): lexer → parser → emitter, `Response.shava(...)`, components, `ShavaBuild` static-site tool
- [ ] Component analyzer (unknown tag/attr checks) + comparisons in `if` conditions
- [ ] Migrations (versioned `ALTER TABLE` support on top of `Schema`)
- [ ] Relationships (`@HasMany` / `@BelongsTo` style helpers)

## Requirements

- **Java 21 or newer** — the framework uses pattern matching for `instanceof`, records, and text blocks.
- **Maven 3.8+** (or any recent Maven) — `run_demo.sh` builds the multi-module project and runs the demo. The SQLite JDBC driver, SLF4J and Gson are pulled automatically from Maven Central; there is nothing to install by hand.
