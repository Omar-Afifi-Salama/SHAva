# SHAva Framework — UML (M + C + V)

Class diagrams of the framework with every attribute and method as of the current code, one per MVC layer. Rendered with Mermaid — native on GitHub.

Notation: `$` = static, `<<interface>>` / `<<abstract>>` = stereotype, `-` private, `+` public.

## M — the model layer (`data`, `annotations.data`)

```mermaid
classDiagram
    direction TB

    class Model~T~ {
        <<abstract>>
        -defaultDb$ : Database
        +use(db : Database)$ void
        +db()$ Database
        +query(type : Class) Query~T~$
        +find(type : Class, id : Object) Optional~T~$
        +save() T
        +delete() boolean
    }

    class Database {
        -dataSource : DataSource
        +RowMapper~T~ interface
        +execute(sql : String, params : Object[]) int
        +insertAndReturnId(sql : String, params : Object[]) long
        +query(sql : String, mapper : RowMapper, params : Object[]) List~T~
        +query(sql : String, type : Class, params : Object[]) List~T~
        +queryOne(sql : String, mapper : RowMapper, params : Object[]) Optional~T~
        +queryOne(sql : String, type : Class, params : Object[]) Optional~T~
        +save(entity : T) T
        +delete(entity : Object) boolean
        +findById(type : Class, id : Object) Optional~T~
        +from(type : Class) Query~T~
        -bindParams(stmt, params) void
        -idExists(meta : EntityMeta, idValue : Object) boolean
        -insert(entity : Object, meta : EntityMeta) void
        -update(entity : Object, meta : EntityMeta, idValue : Object) void
        -columnValues(entity : Object, meta : EntityMeta, includeId : boolean) ColumnValues
        -ColumnValues record : columns, values
    }

    class RowMapper~T~ {
        <<interface>>
        +map(rs : ResultSet) T
    }

    class Query~T~ {
        -ALLOWED_OPERATORS$ : Set
        -db : Database
        -type : Class
        -meta : EntityMeta
        -selectColumns : String = *
        -whereClauses : List
        -params : List
        -orderClauses : List
        -limitValue : Integer
        -offsetValue : Integer
        +select(columns : String...) Query~T~
        +where(column : String, value : Object) Query~T~
        +where(column : String, operator : String, value : Object) Query~T~
        +whereIn(column : String, values : List) Query~T~
        +whereNull(column : String) Query~T~
        +whereNotNull(column : String) Query~T~
        +orderBy(column : String) Query~T~
        +orderByDesc(column : String) Query~T~
        +orderBy(column : String, direction : String) Query~T~
        +limit(n : int) Query~T~
        +offset(n : int) Query~T~
        +get() List~T~
        +first() Optional~T~
        +count() long
        +exists() boolean
        +delete() boolean
        -selectSql() String
        -whereSql(prefix : String) String
        -appendWhere(sql : StringBuilder) void
        -sanitizeIdentifier(id : String) String
    }

    class EntityMeta {
        -CACHE$ : Map
        -tableName : String
        -idField : ColumnField
        -autoIncrement : boolean
        -regularFields : List
        +of(type : Class)$ EntityMeta
        +tableName() String
        +idField() ColumnField
        +isAutoIncrement() boolean
        +regularFields() List
        +allFields() List
        +getIdValue(entity : Object) Object
        +setIdValue(entity : Object, value : Object) void
        +getFieldValue(col : ColumnField, entity : Object) Object
        -read(field : Field, entity : Object) Object
        -write(field : Field, entity : Object, value : Object) void
        +ColumnField record : field, columnName
    }

    class Mapper {
        -BOXED$ : Map
        -CONSTRUCTORS$ : Map
        +row(rs : ResultSet, type : Class) T$
        +bind(type : Class, params : Map) T$
        +BindException : RuntimeException
        -newInstance(type : Class) T
        -newConstructor(type : Class) Constructor
        -setField(field : Field, target : Object, value : Object) void
        -columnIndexes(rs : ResultSet) Map
        -readColumn(rs : ResultSet, index : int, targetType : Class) Object
        -coerce(raw : String, targetType : Class) Object
        -parseNumber(value : String, typeName : String) Object
        -parseBoolean(value : String) Boolean
    }

    class NamingUtils {
        -SAFE$ : Pattern
        +toSnakeCase(input : String)$ String
        +isSafeIdentifier(input : String)$ boolean
    }

    class Schema {
        -db : Database
        +createTable(name : String, definition) void
        +createTableIfNotExists(name : String, definition) void
        +dropTable(name : String) void
        +dropTableIfExists(name : String) void
        -executeCreate(name, definition, ifNotExists) void
        -safe(name : String, what : String)$ String
        +Column record : name, sqlType, required, uniqueKey, defaultValue
        +TableBuilder : id, integer, longInteger, string, text, bool, doubleNumber, timestamp, foreignKey, index
    }

    class SaveHook {
        <<interface>>
        +beforeSave() void
        +afterSave() void
    }

    class DatabaseException {
        +DatabaseException(message : String, cause : Throwable)
    }

    Model --> Database
    Model o-- Query : creates
    Database --> RowMapper : maps rows
    Query --> Database : executes
    Database --> EntityMeta : reflection metadata
    Mapper --> EntityMeta : shared metadata
    Database --> Mapper : row hydration
    Model --> SaveHook : beforeSave / afterSave
    Schema --> Database : DDL
    NamingUtils --> EntityMeta : snake_case convention
    NamingUtils --> Schema : identifier validation
```

**Annotations:** `@Table("name")` — table name override · `@Id(autoIncrement = true)` — primary key (manual ids supported: `save()` checks existence instead of relying on 0) · `@Required` — `Mapper.bind` validation.

**Notable behavior:** with `autoIncrement = false`, `Database.insert` requires the id to be set and includes it in the INSERT; `save()` decides insert-vs-update via `idExists` for manual keys.

## C — the controller/web layer (`http`, `routing`, `filters`, `annotations.http`)

```mermaid
classDiagram
    direction TB

    class Server {
        -DEFAULT_PORT$ : int = 4321
        -DEFAULT_MAX_CONCURRENT_REQUESTS$ : int = 50
        -REQUEST_TIMEOUT_IN_SECONDS$ : int = 30
        -MAX_BODY_BYTES$ : long = 10 MiB
        -port : int
        -registry : RouteRegistry
        -httpServer : HttpServer
        -executor : Executor
        -concurrencyLimit : Semaphore
        +Server()
        +Server(port : int)
        +Server(port : int, maxConcurrentRequests : int)
        +setExecutor(executor : Executor) void
        +setConcurrencyLimit(max : int) void
        +registerControllers(classes : Class[]) void
        +setNotFoundHandler(handler : Function) void
        +setErrorHandler(handler : BiFunction) void
        +start() void
        +stop(delaySeconds : int) void
        -handleExchange(exchange : HttpExchange) void
        -sendBusy(exchange : HttpExchange) void
        -sendServerError(exchange : HttpExchange, e : Exception) void
        -dispatch(exchange : HttpExchange) void
        -readBody(exchange : HttpExchange) String
        -writeResponse(exchange : HttpExchange, res : Response) void
        -parseInput(raw : String, pairDelimiter : String) Map
        -parseInput(raw, pairDelimiter, kvDelimiter) Map
        -parseHeaders(headers : Map) Map
    }

    class Request {
        -GSON$ : Gson
        -MAP_TYPE$ : Type
        -path : String
        -method : String
        -headers : Map
        -cookies : Map
        -pathParams : Map
        -queryParams : Map
        -bodyParams : Map
        -attributes : Map
        -rawBody : String
        +Request(path, method, headers, cookies, pathParams, queryParams, bodyParams)
        +Request(path : String, method : String)
        +getPath() String
        +getMethod() String
        +getHeaders() Map
        +getCookies() Map
        +getPathParams() Map
        +getQueryParams() Map
        +getBodyParams() Map
        +getRawBody() String
        +getAttributes() Map
        +getHeader(key : String) String
        +getCookie(key : String) String
        +getPathParam(key : String) String
        +getQueryParam(key : String) String
        +getBodyParam(key : String) String
        +getAttribute(key : String) Object
        +param(key : String) String
        +setHeader(header : String, value : String) Request
        +setCookie(key : String, value : String) Request
        +setPathParams(params : Map) Request
        +setRawBody(rawBody : String) Request
        +setAttribute(key : String, value : Object) Request
        +jsonBody() Map
        +jsonBody(type : Class) T
        +attributes() Map
    }

    class Response {
        +DEFAULT_CONTENT_TYPE$ : String
        -GSON$ : Gson
        -statusCode : int = 200
        -headers : Map
        -body : byte[]
        +Response()
        +Response(statusCode, contentType, body, headers)
        +getStatusCode() int
        +getHeaders() Map
        +getBody() byte[]
        +getContentType() String
        +setStatusCode(code : int) Response
        +setContentType(type : String) Response
        +setBody(body : byte[]) Response
        +setBody(body : String) Response
        +setHeader(k : String, v : String) Response
        +setCookie(name : String, value : String) Response
        +setCookie(name : String, value : String, attributes : String) Response
        +html(html : String)$ Response
        +text(text : String)$ Response
        +json(value : Object)$ Response
        +jsonRaw(serialized : String)$ Response
        +redirect(url : String)$ Response
        +error(code : int, message : String)$ Response
        -escape(s : String)$ String
        -defaultHeaders()$ Map
    }

    class Sessions {
        +COOKIE_NAME$ : String
        -DEFAULT_MAX_SESSION_AGE_IN_SECONDS$ : long = 7 days
        -STORE$ : Map
        -SessionData record : data, createdAt
        +start()$ Session
        +from(req : Request)$ Optional
        +destroy(req : Request)$ void
        +expire(res : Response)$ Response
        -isExpired(entry : SessionData)$ boolean
        +sweep()$ void
        +Session record : token, data, cookie()
    }

    class RouteRegistry {
        -routes : List
        -staticFileHandler : StaticFileHandler
        -notFoundHandler : Function
        -errorHandler : BiFunction
        +register(classes : Class[]) void
        +setNotFoundHandler(handler : Function) void
        +setErrorHandler(handler : BiFunction) void
        +dispatch(req : Request) Response
        -registerController(cls : Class) void
        -specificity(route : Route)$ int
        -normalizePath(base : String, methodPath : String) String
        -compilePathToRegex(path : String, paramNamesOut : List) Pattern
        -instantiateFilters(use : Use) List
    }

    class Route {
        -httpMethod : String
        -pathPattern : Pattern
        -paramNames : List
        -controllerInstance : Object
        -targetMethod : Method
        -filters : List
        +matchesPath(requestPath : String) boolean
        +matchesMethod(method : String) boolean
        +matches(method : String, requestPath : String) boolean
        +extractPathParams(requestPath : String) Map
        +getHttpMethod() String
        +getPathPattern() Pattern
        +getParamNames() List
        +getControllerInstance() Object
        +getTargetMethod() Method
        +getFilters() List
    }

    class Filter {
        <<interface>>
        +doFilter(req : Request, chain : FilterChain) Response
    }

    class FilterChain {
        -filters : List
        -controllerInstance : Object
        -targetMethod : Method
        -errorHandler : BiFunction
        -index : int = 0
        +next(req : Request) Response
    }

    class StaticFileHandler {
        -publicDir : String
        -DEFAULT_MIME_TYPE$ : String
        +serve(requestPath : String) Response
        -getMimeType(filePath : Path) String
    }

    class Logging {
        <<utility filter>>
        -RESET$ : String
        -BOLD$ : String
        +doFilter(req : Request, chain : FilterChain) Response
        -log(req : Request, res : Response, ms : long) void
        -color(code : int, text : String)$ String
        -methodColor(method : String)$ int
        -statusColor(status : int)$ int
        -bytes(n : int)$ String
    }

    Server --> RouteRegistry : dispatch
    Server --> Request : parses into
    Server --> Response : writes
    RouteRegistry o-- Route : specificity-sorted
    RouteRegistry --> FilterChain : builds per request
    FilterChain --> Filter : runs in order
    Logging ..|> Filter
    StaticFileHandler --> Response
    RouteRegistry --> StaticFileHandler : GET fallback
    Response --> Sessions : cookie helpers
    FilterChain --> Filter : error handler wraps failures
```

**Annotations:** `@Controller("/base")` · `@Get / @Post / @Put / @Delete / @Patch / @Options("path")` · `@Use({Filter.class})` — class or method level.

**Notable behavior:** routes are sorted by path **specificity** before matching (static segments beat params); body reads are capped at 10 MiB; concurrency is limited by a semaphore (`503` when saturated); sessions expire after 7 days and `sweep()` prunes stale entries; the error handler configured on `Server`/`RouteRegistry` wraps controller failures via `FilterChain`.

## V — the view layer (`view`)

```mermaid
classDiagram
    direction TB

    class Transpiler {
        -MAX_FILE_SIZE_BYTES$ : long = 16 MiB
        -sourceCode : String
        -globals : Map
        +Transpiler(source : String)
        +Transpiler(source : String, globals : Map)
        +fromFile(path : Path)$ Transpiler
        +fromFile(path : Path, globals : Map)$ Transpiler
        +transpile()$ String
        +transpile(type : LexType)$ String
        +write(path : Path)$ void
        +write(filename : String)$ void
    }

    class Main {
        +main(args : String[])$ void
    }

    class Lexer {
        <<abstract>>
        -keywords$ : Map
        -sourceCode : String
        -codeLength : int
        -tokens : List
        -lexErrors : List
        -current : int
        -line : int
        +lex()* LexList
        -lexNumber() void
        -lexString() void
        -lexIdentifier() void
        -addLexError(type, message) void
        -countNewlines(from, to) void
    }

    class CLexer {
        +lex() LexList
    }

    class Token {
        +TokenType enum : punctuation, operators, keywords, values
        +VarType enum : STRING, INT, DOUBLE, BOOL, VOID
        +Token record : type, lexeme, line
        +LexError record : error, message, line, col
        +LexList record : tokens, errors
    }

    class AST {
        +Expr interface : Literal, Variable, Unary, Binary, Cast, Call
        +Stmt interface : Declaration, FunctionDeclaration, Assignment, Block, If, While, Return, Yield, VoidTag, BlockTag, Call
        +Parameter record : type, name
        +TagAttribute record : name, val
    }

    class Parser {
        -VoidTags$ : Map
        -tokens : List
        -current : int
        +parse() List~Stmt~
        -expression() Expr
        -statement() Stmt
        -declaration() Declaration
        -function() FunctionDeclaration
        -tagStatement() Stmt
        -call() Call
        -forStatement() Block
        -ifStatement() If
    }

    class Resolver {
        -stmts : List
        -html : StringBuilder
        -variables : Map
        -functions : Map
        -depth : int
        -Signal exception : isYield, value
        +resolve() String
        -execute(stmt : Stmt) void
        -eval(expr : Expr) Object
        -binary(b : Binary) Object
        -arithmetic(l, op, r) Object
        -cast(obj, target) Object
        -callFunction(call : Call) Object
        -openTag(name, attributes) void
        -emitBlockTag(tag : BlockTag) void
        -escape(s : String) String
    }

    Transpiler --> Lexer : lex
    Transpiler --> Parser : parse
    Transpiler --> Resolver : resolve
    Transpiler --> Token : LexList
    Parser --> Token : tokens
    Parser --> AST : builds
    Resolver --> AST : executes
    Resolver --> Token : VarType casts
    Lexer --> Token : tokens + errors
    Main --> Transpiler : CLI
    Response ..> Transpiler : Response.shava(view, context)
```

**Annotations:** none — the view layer is plain Java.

**Notable behavior:** the pipeline is `Transpiler.fromFile → CLexer.lex (all lex errors collected at once, line:col) → Parser.parse (throws on first syntax error) → Resolver.resolve (tree-walking interpreter that renders HTML)`. Templates receive **globals** seeded from Java (`Response.shava(view, context)`); attribute values and `yield` output are HTML-escaped; `yield` unwinds to the enclosing block tag via a `Signal` exception; for-loops desugar to while-loops at parse time. Known limitations: no lists or object access yet (scalar globals only), `to_int` casts only from double, attribute values must be strings, and scope is global apart from function parameters.
