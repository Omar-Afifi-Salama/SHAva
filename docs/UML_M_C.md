# UML — M and C Layers (detailed)

> Detailed, current class diagram of the data layer (M) and the
> controller/routing side (C), plus sequence diagrams for the two flows.
> The older `UML.md` predates the data layer and the API features;
> this document supersedes it for M/C.
>
> Notation: `~T~` means generics (`Query~T~` is `Query<T>`); `$` after a
> member means static; `Object...` is Java varargs. Parameter types are
> shown for every method.

## Class diagram

```mermaid
classDiagram
    direction TB

    namespace http {
        class Server {
            -int port
            -RouteRegistry registry
            -Executor executor
            -HttpServer httpServer
            +Server(port int)
            +Server(port int, threads int)
            +setExecutor(executor Executor) void
            +registerControllers(classes Class[]) void
            +setNotFoundHandler(handler Function~Request,Response~) void
            +setErrorHandler(handler BiFunction~Request,Exception,Response~) void
            +start() void
            +stop(delaySeconds int) void
        }
        class Request {
            -String path
            -String method
            -Map~String,String~ headers
            -Map~String,String~ cookies
            -Map~String,String~ pathParams
            -Map~String,String~ queryParams
            -Map~String,String~ bodyParams
            -String rawBody
            -Map~String,Object~ attributes
            +getPath() String
            +getMethod() String
            +getHeader(key String) String
            +getCookie(key String) String
            +getPathParam(key String) String
            +getQueryParam(key String) String
            +getBodyParam(key String) String
            +jsonBody() Map~String,Object~
            +attributes() Map~String,Object~
            +setPathParams(pathParams Map~String,String~) Request
            +setRawBody(rawBody String) Request
        }
        class Response {
            -int statusCode
            -String contentType
            -Map~String,String~ headers
            -byte[] body
            +html(body String)$ Response
            +json(json String)$ Response
            +text(text String)$ Response
            +redirect(url String)$ Response
            +error(code int, message String)$ Response
            +setStatusCode(code int) Response
            +setContentType(type String) Response
            +setHeader(name String, value String) Response
            +setBody(body String) Response
            +setBody(body byte[]) Response
        }
        class Sessions {
            -Map~String,Map~String,Map~~ STORE$
            +COOKIE_NAME String$
            +start() Session
            +from(req Request) Optional~Session~
            +destroy(req Request) void
            +expiredCookie()$ String
        }
        class Session {
            <<record>>
            +String token
            +Map~String,Object~ data
            +cookie() String
        }
    }

    namespace routing {
        class RouteRegistry {
            -List~Route~ routes
            -StaticFileHandler staticFileHandler
            -notFoundHandler Function~Request,Response~
            -errorHandler BiFunction~Request,Exception,Response~
            +register(classes Class[]) void
            +setNotFoundHandler(handler Function~Request,Response~) void
            +setErrorHandler(handler BiFunction~Request,Exception,Response~) void
            +dispatch(req Request) Response
        }
        class Route {
            -String httpMethod
            -Pattern pathPattern
            -List~String~ paramNames
            -Object controllerInstance
            -Method targetMethod
            -List~Filter~ filters
            +matches(method String, requestPath String) boolean
            +extractPathParams(requestPath String) Map~String,String~
            +getFilters() List~Filter~
            +getTargetMethod() Method
        }
        class Filter {
            <<interface>>
            +doFilter(req Request, chain FilterChain) Response
        }
        class FilterChain {
            -List~Filter~ filters
            -Object controllerInstance
            -Method targetMethod
            -BiFunction~Request,Exception,Response~ errorHandler
            -int index
            +next(req Request) Response
        }
        class StaticFileHandler {
            -String publicDir
            +serve(requestPath String) Response
        }
    }

    namespace annotations_http {
        class Controller {
            <<annotation>>
            +value() String
        }
        class Get {
            <<annotation>>
            +value() String
        }
        class Post {
            <<annotation>>
            +value() String
        }
        class Use {
            <<annotation>>
            +value() List
        }
    }

    namespace annotations_data {
        class Table {
            <<annotation>>
            +value() String
        }
        class Id {
            <<annotation>>
            +autoIncrement() boolean
        }
        class Required {
            <<annotation>>
        }
    }

    namespace data {
        class Database {
            -DataSource dataSource
            -IN_TRANSACTION ThreadLocal
            +execute(sql String, params Object...) int
            +insertAndReturnId(sql String, params Object...) long
            +query(sql String, mapper RowMapper~T~, params Object...) List~T~
            +query(sql String, type Class~T~, params Object...) List~T~
            +queryOne(sql String, mapper RowMapper~T~, params Object...) Optional~T~
            +queryOne(sql String, type Class~T~, params Object...) Optional~T~
            +save(entity T) T
            +delete(entity Object) boolean
            +findById(type Class~T~, id Object) Optional~T~
            +from(type Class~T~) Query~T~
            +insertAll(entities List~T~) void
            +transaction(work Function~TxContext,T~) T
        }
        class TxContext {
            -Connection connection
            +execute(sql String, params Object...) int
            +query(sql String, mapper RowMapper~T~, params Object...) List~T~
            +queryOne(sql String, mapper RowMapper~T~, params Object...) Optional~T~
            +insertAll(entities List~T~) void
            -insertOne(entity Object, meta EntityMeta) void
            -commit() void
            -rollback() void
            -close() void
        }
        class EntityMeta {
            -CACHE Map$
            -String tableName
            -ColumnField idField
            -boolean autoIncrement
            -List~ColumnField~ regularFields
            +of(type Class)$ EntityMeta
            +getIdValue(entity Object) Object
            +setIdValue(entity Object, value Object) void
            +getFieldValue(col ColumnField, entity Object) Object
        }
        class ColumnField {
            <<record>>
            +Field field
            +String columnName
        }
        class RowMapper~T~ {
            <<interface>>
            +map(rs ResultSet) T
        }
        class AutoMapper~T~ {
            -Constructor~T~ constructor
            -FieldMeta[] fields
            +of(type Class~T~)$ AutoMapper~T~
            +map(rs ResultSet) T
        }
        class FormMapper~T~ {
            -Constructor~T~ constructor
            -FieldMeta[] fields
            +of(type Class~T~)$ FormMapper~T~
            +bind(type Class~T~, params Map~String,String~)$ T
            +bind(params Map~String,String~) T
        }
        class Query~T~ {
            -Database db
            -Class~T~ type
            -EntityMeta meta
            -List~String~ whereClauses
            -List~Object~ params
            -List~String~ orderClauses
            -Integer limitValue
            -Integer offsetValue
            +where(column String, value Object) Query~T~
            +where(column String, operator String, value Object) Query~T~
            +whereIn(column String, values List) Query~T~
            +whereNull(column String) Query~T~
            +whereNotNull(column String) Query~T~
            +orderBy(column String) Query~T~
            +orderByDesc(column String) Query~T~
            +limit(limit int) Query~T~
            +offset(offset int) Query~T~
            +get() List~T~
            +first() Optional~T~
            +count() long
            +exists() boolean
            +delete() int
        }
        class Model~T~ {
            <<abstract>>
            -defaultDb Database$
            +use(db Database)$ void
            -db()$ Database
            +query(type Class~M~)$ Query~M~
            +find(type Class~M~, id Object)$ Optional~M~
            +save() T
            +delete() boolean
        }
        class Schema {
            -Database db
            +createTable(name String, definition Consumer~TableBuilder~) void
            +createTableIfNotExists(name String, definition Consumer~TableBuilder~) void
            +dropTable(name String) void
            +dropTableIfExists(name String) void
        }
        class TableBuilder {
            -String primaryKeySql
            -List~Column~ columns
            -List~String~ foreignKeys
            -List~String~ indexColumns
            +id() TableBuilder
            +id(name String) TableBuilder
            +integer(name String) Column
            +string(name String) Column
            +text(name String) Column
            +bool(name String) Column
            +timestamp(name String) Column
            +foreignKey(columnName String, refTable String, refColumn String) TableBuilder
            +index(column String) TableBuilder
            -buildColumns() String
        }
        class Column {
            -String name
            -String sqlType
            -boolean notNull
            -boolean unique
            -Object defaultValue
            +notNull() Column
            +unique() Column
            +defaultValue(value Object) Column
            -toSql() String
        }
        class NamingUtils {
            +toSnakeCase(camelCase String)$ String
            +isSafeIdentifier(identifier String)$ boolean
        }
        class SaveHook {
            <<interface>>
            +beforeSave() void
            +afterSave() void
        }
        class DatabaseException {
            <<exception>>
        }
        class BindException {
            <<exception>>
        }
    }

    namespace json {
        class Json {
            -FIELD_CACHE Map$
            +serialize(value Object)$ String
            +parse(text String)$ Object
        }
        class JsonException {
            <<exception>>
        }
    }

    namespace demo {
        class User {
            <<model>>
            -int id
            -String username
            -String password
        }
        class Note {
            <<model>>
            -int id
            -int userId
            -String title
            -String body
            -String createdAt
        }
        class ApiController {
            +health(req Request) Response
            +login(req Request) Response
            +whoami(req Request) Response
            +logout(req Request) Response
        }
        class NoteController {
            +index(req Request) Response
            +create(req Request) Response
            +show(req Request) Response
            +destroy(req Request) Response
        }
        class AuthFilter {
            +doFilter(req Request, chain FilterChain) Response
        }
    }

    class DataSource["javax.sql.DataSource"]
    class Connection["java.sql.Connection"]

    %% C layer wiring
    Server o-- RouteRegistry : owns
    Server ..> Request : builds per exchange
    Server ..> Response : serializes back
    RouteRegistry o-- Route : many
    RouteRegistry --> StaticFileHandler : fallback for GET
    RouteRegistry ..> FilterChain : creates per request
    FilterChain o-- Filter : runs in order
    Route o-- Filter : class + method filters
    Route ..> FilterChain : passes controller + method

    %% C layer sessions and state
    Sessions --> Request : reads session cookie
    Sessions o-- Session : stores per token
    Request ..> Json : jsonBody() parses rawBody

    %% M layer wiring
    Database o-- DataSource : borrows per call
    Database ..> EntityMeta : SQL from metadata
    Database ..> RowMapper : maps rows
    Database ..> TxContext : creates per transaction
    Database ..> SaveHook : invokes before/afterSave
    TxContext o-- Connection : holds for the tx
    Model o-- Database : static defaultDb
    Model ..> Query : via Database.from()
    Query o-- Database : terminals execute here
    Query ..> EntityMeta : table + columns
    AutoMapper ..|> RowMapper
    EntityMeta o-- ColumnField : id + regular
    EntityMeta ..> NamingUtils : snake_case + validation
    FormMapper ..> NamingUtils : param name mapping
    Query ..> NamingUtils : identifier sanitizing
    Schema ..> NamingUtils : table name validation
    TableBuilder ..> NamingUtils : column/index validation

    %% Schema building
    Schema o-- TableBuilder : one per table
    TableBuilder o-- Column : definitions
    Schema --> Database : executes DDL

    %% annotations in use
    User --|> Model
    Note --|> Model
    User ..> Id : on field
    User ..> Table : on class
    Note ..> Id : on field
    NoteController ..> Model : queries/saves notes
    NoteController ..> Query : filters and lists
    ApiController --> Sessions : login/whoami/logout
    ApiController ..> Request : jsonBody() + attributes()
    ApiController --> Model : find/query
    AuthFilter ..|> Filter
    FormMapper ..> Required : enforces

    DatabaseException --|> RuntimeException
    BindException --|> RuntimeException
    JsonException --|> RuntimeException
```

## How to read it

- **Solid `o--`** = composition/ownership (the object holds the other).
- **Dashed `..>`** = dependency (creates, calls, reads metadata).
- **`--|>` / `..|>`** = inheritance / interface implementation.
- `$` after a member = static. `~T~` = generics (`Query~T~` is `Query<T>`).
- Parameter types are Java source types with mermaid generic syntax
  (`Map~String,String~` is `Map<String, String>`; `Object...` is varargs).

## The two flows, as sequence diagrams

### C flow: a request through the pipeline

```mermaid
sequenceDiagram
    participant Client
    participant Server
    participant Registry as RouteRegistry
    participant Chain as FilterChain
    participant Filter as AuthFilter (etc.)
    participant Controller as NoteController
    participant Model as Model/Query

    Client->>Server: GET /notes
    Server->>Server: parse path, headers, cookies, query, body
    Server->>Registry: dispatch(Request)
    Registry->>Registry: match method + path regex,
    Registry->>Registry: extract path params
    Registry->>Chain: new FilterChain(filters, controller, method, errorHandler)
    Chain->>Filter: doFilter(req, chain)
    Filter->>Filter: check session cookie (Sessions.from)
    Filter->>Chain: next(req)   [or short-circuit: redirect to /login]
    Chain->>Controller: invoke method (reflection)
    Controller->>Model: Model.query(Note.class).where("userId", ...).get()
    Model-->>Controller: List<Note>
    Controller-->>Chain: Response (html/json)
    Chain-->>Registry: Response   [on exception: errorHandler, floor to default]
    Registry-->>Server: Response
    Server-->>Client: status + headers + body
```

### M flow: save() — insert path

```mermaid
sequenceDiagram
    participant Caller as Controller
    participant Model as note (Model)
    participant DB as Database
    participant Meta as EntityMeta (cached)
    participant JDBC as DataSource / SQLite

    Caller->>Model: note.save()
    Model->>DB: db.save(note)
    DB->>Meta: EntityMeta.of(Note.class)
    Meta-->>DB: tableName, idField, regularFields
    DB->>DB: id == null/0 → INSERT path
    DB->>Meta: getFieldValue(col, note) per field
    DB->>DB: build "INSERT INTO note (...) VALUES (?, ...)"
    DB->>JDBC: prepare(RETURN_GENERATED_KEYS) + bind + executeUpdate
    JDBC-->>DB: generated key (the new id)
    DB->>Meta: setIdValue(note, id)   ← object now knows its id
    DB-->>Model: note
    Model-->>Caller: note
```

Notes on the diagram's deliberate omissions:

- `DatabaseException`/`BindException`/`JsonException` extend the JDK's
  `RuntimeException` (shown, but JDK classes themselves are labeled boxes:
  `javax.sql.DataSource`, `java.sql.Connection`).
- `NamingUtils` is a pure function utility consumed by EntityMeta,
  AutoMapper, FormMapper, Query, Schema, TableBuilder and Column — its
  relationships are drawn for the main consumers.
- The teammate's `com.framework.view` transpiler (the V layer) is out of
  scope here by design.
