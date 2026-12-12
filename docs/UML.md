# SHAva Framework — UML

Class diagrams of the **framework only** (`com.framework.*`) — the demo application (`com.demo.*`) is intentionally excluded. Rendered with Mermaid (native on GitHub). One diagram per MVC layer so each layer reads as a unit:

- **M** — the model layer (`data`, `annotations.data`)
- **C** — the controller/web layer (`http`, `routing`, `annotations.http`, `filters`)
- **V** — the view layer (`view`)

## M — the model layer

```mermaid
classDiagram
    direction TB

    class Model~T~ {
        <<abstract>>
        +use(Database)$ void
        +db() Database$
        +query(Class) Query~T~$
        +find(Class, id) Optional~T~$
        +save() T
        +delete() boolean
    }
    class Database {
        +execute(sql, params...) int
        +query(sql, RowMapper, params...) List~T~
        +queryOne(sql, type, params...) Optional~T~
        +insertAndReturnId(sql, params...) long
        +save(entity) T
        +delete(entity) boolean
        +findById(type, id) Optional~T~
        +from(type) Query~T~
    }
    class RowMapper {
        <<interface>>
        +map(ResultSet) T
    }
    class Query~T~ {
        +where(col, value) Query
        +where(col, op, value) Query
        +orderByDesc(col) Query
        +limit(n) Query
        +get() List~T~
        +first() Optional~T~
        +count() long
        +exists() boolean
        +delete() boolean
    }
    class EntityMeta {
        +of(Class) EntityMeta$
        +tableName() String
        +regularFields() List
        +allFields() List
        +getIdValue(entity) Object
    }
    class Mapper {
        +row(ResultSet, Class) T$
        +bind(Class, Map) T$
    }
    class SaveHook {
        <<interface>>
        +beforeSave()
        +afterSave()
    }
    class Schema {
        +createTableIfNotExists(name, def)
        +dropTableIfExists(name)
    }
    class NamingUtils {
        +toSnakeCase(String) String$
        +isSafeIdentifier(String) boolean$
    }

    Model --> Database
    Model o-- Query : creates
    Database --> RowMapper : maps rows
    Query --> Database : executes
    Database --> EntityMeta : reflection metadata
    Mapper --> EntityMeta : shared metadata
    Database --> Mapper : row hydration
    Model --> SaveHook : beforeSave/afterSave
    Schema --> Database : DDL
    NamingUtils --> EntityMeta : snake_case convention
    NamingUtils --> Schema : identifier validation
```

**Reading it:** `EntityMeta` scans a model class once (snake_case conventions via `NamingUtils`); `Database` writes bound SQL from that metadata; `Query` is the fluent builder; `Mapper` hydrates `ResultSet` rows and form params into objects; `Model<T>` is the ActiveRecord facade; `Schema` builds `CREATE TABLE` statements.

## C — the controller/web layer

```mermaid
classDiagram
    direction TB

    class Server {
        +Server(port)
        +registerControllers(Class...)
        +start()
    }
    class Request {
        +getMethod() String
        +getPath() String
        +param(name) String
        +getBodyParam(name) String
        +getCookie(name) String
        +jsonBody() Map
        +attributes() Map
    }
    class Response {
        +html(String) Response$
        +json(Object) Response$
        +text(String) Response$
        +redirect(String) Response$
        +shava(String, Map) Response$
        +error(int, String) Response$
        +setCookie(name, value, attrs) Response
        +setHeader(k, v) Response
    }
    class Sessions {
        +start() Session$
        +from(Request) Optional$
        +destroy(Request)$
        +expiredCookie() String$
    }
    class RouteRegistry {
        +register(Class)
        +dispatch(Request) Response
    }
    class Route {
        method
        pattern
        handler
        filters
    }
    class Filter {
        <<interface>>
        +doFilter(Request, FilterChain) Response
    }
    class FilterChain {
        +next(Request) Response
    }
    class Logging {
        <<utility filter>>
        +doFilter(Request, FilterChain) Response
    }
    class StaticFileHandler {
        +handle(Request) Response
    }

    Server --> RouteRegistry : dispatch
    Server --> Request : parses into
    Server --> Response : writes
    RouteRegistry o-- Route
    RouteRegistry --> FilterChain : builds per request
    FilterChain --> Filter : runs in order
    Logging ..|> Filter
    Route --> StaticFileHandler : fallback (GET only)
    Response --> Sessions : cookie helpers
```

**Reading it:** `Server` parses the exchange into a `Request`, `RouteRegistry` matches a `Route`, a fresh `FilterChain` runs the `@Use` filters (built-ins like `Logging`, app filters like auth), and the controller returns a `Response`. Unmatched `GET`s fall through to `StaticFileHandler`. `Sessions` is the framework-level cookie session store; controllers never parse cookies by hand.

## V — the view layer

```mermaid
classDiagram
    direction TB

    class ViewEngine {
        +withDefaults() ViewEngine$
        +render(view, context) String
        +compile(file) Compilation
    }
    class Lexer {
        +lex() LexList
    }
    class Parser {
        +parse() Compilation
    }
    class Emitter {
        +renderPage(Compilation, Map) String
    }
    class ErrorList {
        +add(line, col, msg)
        +report() String
    }
    class ShavaCompileException {
        +report String
    }
    class Compilation {
        frontMatter
        params
        body
        errors
    }
    class ShavaBuild {
        +main(args)$
    }

    ViewEngine --> Lexer
    ViewEngine --> Parser
    ViewEngine --> Emitter
    Lexer --> ErrorList : collects ALL errors
    Parser --> ErrorList
    Parser --> Compilation : produces
    Emitter --> Compilation : renders
    ViewEngine --> ShavaCompileException : throws on errors
    ShavaBuild --> ViewEngine : static site mode
```

**Reading it:** a compiler pipeline — `Lexer` (indentation tokens) → `Parser` (AST → `Compilation`) → `Emitter` (AST + context → HTML, escaped). `ErrorList` collects every compile error and reports them all at once (`file:line:col` + caret). `ViewEngine` owns file loading and Capitalized component lookup; `Response.shava(...)` is the C↔V bridge; `ShavaBuild` bakes views to static HTML.
