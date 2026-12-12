# SHAva Framework — UML

Class diagram of the **framework only** (`com.framework.*`) — the demo application (`com.demo.*`) is intentionally excluded. Rendered with Mermaid, which GitHub displays natively.

```mermaid
classDiagram
    direction TB

    %% ─── HTTP layer ───
    class Server {
        +Server(port)
        +registerControllers(Class...)
        +start()
        +setNotFoundHandler(Handler)
        +setErrorHandler(Handler)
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

    %% ─── Routing layer ───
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
    class StaticFileHandler {
        +handle(Request) Response
    }

    %% ─── Data layer (the M) ───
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
        +orderBy(col) Query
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

    %% ─── View layer (the V) ───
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
    class ShavaBuild {
        +main(args)$
    }
    class Compilation {
        frontMatter
        params
        body
        errors
    }

    %% ─── Relationships ───
    Server --> RouteRegistry : dispatch
    Server --> Request : parses into
    Server --> Response : writes
    RouteRegistry o-- Route
    RouteRegistry --> FilterChain : builds per request
    FilterChain --> Filter : runs in order
    Route --> StaticFileHandler : fallback (GET only)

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

    ViewEngine --> Lexer
    ViewEngine --> Parser
    ViewEngine --> Emitter
    Lexer --> ErrorList : collects ALL errors
    Parser --> ErrorList
    Parser --> Compilation : produces
    Emitter --> Compilation : renders
    Response --> ViewEngine : Response.shava(...)
    ShavaBuild --> ViewEngine : static site mode
```

## Reading the diagram

- **Request flow:** `Server` parses the exchange into a `Request`, `RouteRegistry` matches a `Route`, a fresh `FilterChain` runs the `@Use` filters, and the controller returns a `Response` that `Server` writes back. Unmatched `GET`s fall through to `StaticFileHandler`.
- **Model layer:** everything is metadata-driven — `EntityMeta` scans a model class once (snake_case conventions via `NamingUtils`), `Database` writes bound SQL from it, `Query` is the fluent builder, and `Mapper` turns `ResultSet` rows and form params into objects. `Model<T>` is the ActiveRecord facade.
- **View layer:** a compiler pipeline — `Lexer` (indentation tokens) → `Parser` (AST → `Compilation`) → `Emitter` (AST + context → HTML, escaped). `ErrorList` collects every compile error and reports them all at once. `ViewEngine` owns file loading and component lookup; `Response.shava(...)` is the C↔V bridge; `ShavaBuild` is the static-site mode.
