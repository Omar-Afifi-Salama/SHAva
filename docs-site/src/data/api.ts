/**
 * The documented SHAva API surface, organized by MVC layer.
 * Each class gets: purpose, members (table), a code example, and an
 * "internal" marker when it is framework machinery, not user-facing API.
 */

export type LayerId = "C" | "M" | "V";

export interface Member {
  sig: string;
  desc: string;
}

export interface ClassInfo {
  name: string;
  layer: LayerId;
  kind: "class" | "interface" | "abstract class" | "utility" | "annotation" | "language guide";
  /** framework machinery; not part of the user-facing API */
  internal?: boolean;
  purpose: string;
  fields: Member[];
  methods: Member[];
  example: string;
  extends?: string;
  implements?: string[];
}

export interface Layer {
  id: LayerId;
  name: string;
  color: string;
  tagline: string;
  /** true while the layer is being rebuilt */
  inDevelopment?: boolean;
  classes: ClassInfo[];
}

/* ------------------------------------------------------------------ */
/* C: the controller/web layer                                        */
/* ------------------------------------------------------------------ */

const C_CLASSES: ClassInfo[] = [
  {
    name: "Server",
    layer: "C",
    kind: "class",
    purpose: "Boots the JDK's built-in HTTP server, parses requests, and writes responses.",
    fields: [
      { sig: "DEFAULT_PORT : int = 4321", desc: "port used when none is given" },
      { sig: "MAX_BODY_BYTES : long = 10 MiB", desc: "request body size cap" },
    ],
    methods: [
      { sig: "Server()", desc: "starts on the default port with default concurrency" },
      { sig: "Server(port : int)", desc: "explicit port" },
      { sig: "Server(port : int, maxConcurrentRequests : int)", desc: "port + concurrency cap" },
      { sig: "registerControllers(vararg classes : Class)", desc: "scans @Controller classes" },
      { sig: "setExecutor(executor : Executor)", desc: "custom thread pool" },
      { sig: "setConcurrencyLimit(max : int)", desc: "503 when saturated" },
      { sig: "setNotFoundHandler(handler : (Request) -> Response)", desc: "custom 404 page" },
      { sig: "setErrorHandler(handler : (Request, Exception) -> Response)", desc: "custom 500 handling" },
      { sig: "start()", desc: "binds and begins serving" },
      { sig: "stop(delaySeconds : int)", desc: "graceful shutdown" },
    ],
    example: `Database db = new Database(new SQLiteDataSource());
Model.use(db);

Server server = new Server(3000);
server.registerControllers(UserController.class, PostController.class);
server.start();`,
  },
  {
    name: "Request",
    layer: "C",
    kind: "class",
    purpose: "Everything the server parsed for one request, with null-safe lookups.",
    fields: [
      { sig: "path : String", desc: "request path, e.g. /posts/42" },
      { sig: "method : String", desc: "uppercased HTTP method" },
      { sig: "headers / cookies / pathParams / queryParams / bodyParams : Map", desc: "parsed request data" },
      { sig: "attributes : Map<String, Object>", desc: "filter -> controller state" },
    ],
    methods: [
      { sig: "param(key : String) : String", desc: "path param -> query param -> body param" },
      { sig: "getBodyParam(key : String) : String", desc: "form-encoded body lookup" },
      { sig: "getCookie(key : String) : String", desc: "cookie lookup" },
      { sig: "getHeader(key : String) : String", desc: "header lookup" },
      { sig: "jsonBody() : Map<String, Object>", desc: "parsed JSON body (Gson); null for forms" },
      { sig: "jsonBody(type : Class<T>) : T", desc: "JSON body deserialized into a type" },
      { sig: "setAttribute(key, value) / getAttribute(key)", desc: "request-scoped state" },
      { sig: "setRawBody(raw : String)", desc: "set by the server for JSON requests" },
    ],
    example: `@Post("/:id/vote")
public Response vote(Request req) {
    Map<String, Object> body = req.jsonBody();          // or req.jsonBody(VoteInput.class)
    String id = req.param("id");                         // path -> query -> body
    String token = req.getCookie("session");
    return Response.json(Map.of("postId", id));
}`,
  },
  {
    name: "Response",
    layer: "C",
    kind: "class",
    purpose: "Fluent response builder with static factories. One headers map; Content-Type is just a header.",
    fields: [
      { sig: "DEFAULT_CONTENT_TYPE : String", desc: "text/html; charset=UTF-8" },
      { sig: "statusCode : int = 200", desc: "HTTP status" },
    ],
    methods: [
      { sig: "html(html : String)$ : Response", desc: "text/html factory" },
      { sig: "json(value : Object)$ : Response", desc: "serialized by Gson, properly escaped" },
      { sig: "jsonRaw(serialized : String)$ : Response", desc: "pre-serialized JSON" },
      { sig: "text(text : String)$ : Response", desc: "text/plain factory" },
      { sig: "redirect(url : String)$ : Response", desc: "302 + Location" },
      { sig: "error(code : int, message : String)$ : Response", desc: "minimal error page" },
      { sig: "setCookie(name, value, attributes) : Response", desc: "Set-Cookie builder" },
      { sig: "setHeader(k, v) / setContentType(t) / setStatusCode(c)", desc: "chainable setters" },
    ],
    example: `return Response.json(Map.of("status", "ok"))
    .setStatusCode(201)
    .setHeader("X-Request-Id", id)
    .setCookie("session", token, "Path=/; HttpOnly");`,
  },
  {
    name: "Sessions",
    layer: "C",
    kind: "utility",
    purpose: "Framework-level cookie sessions: token -> attribute map, 7-day expiry, automatic sweep.",
    fields: [
      { sig: "COOKIE_NAME : String = \"session\"", desc: "the session cookie name" },
      { sig: "DEFAULT_MAX_SESSION_AGE_IN_SECONDS = 7 days", desc: "expiry window" },
    ],
    methods: [
      { sig: "start()$ : Session", desc: "create a session; attach with session.cookie()" },
      { sig: "from(req : Request)$ : Optional<Session>", desc: "the request's session, empty if absent/expired" },
      { sig: "destroy(req : Request)$ : void", desc: "remove the session (logout)" },
      { sig: "expire(res : Response)$ : Response", desc: "header that expires the cookie" },
      { sig: "sweep()$", desc: "prune expired entries" },
      { sig: "Session.cookie() : String", desc: "the Set-Cookie header value" },
    ],
    example: `Sessions.Session session = Sessions.start();
session.data().put("userId", user.getId());
return Response.redirect("/feed").setHeader("Set-Cookie", session.cookie());

Optional<Sessions.Session> current = Sessions.from(req);
Sessions.destroy(req); // logout`,
  },
  {
    name: "Logging",
    layer: "C",
    kind: "utility",
    purpose: "Built-in Morgan-style request logger: one colored line per completed request.",
    fields: [],
    methods: [
      { sig: "doFilter(req, chain) : Response", desc: "times the chain, then logs method/path/status/ms/size" },
    ],
    example: `@Controller("/feed")
@Use(Logging.class)          // that's the whole integration
public class FeedController {
    // logs: GET /feed 200 4.13 ms - 1.2kb
}`,
  },
  {
    name: "Filter",
    layer: "C",
    kind: "interface",
    purpose: "Middleware interface: wrap the chain, observe requests and responses, or short-circuit.",
    fields: [],
    methods: [
      { sig: "doFilter(req : Request, chain : FilterChain) : Response", desc: "call chain.next(req) to continue, or return your own Response to stop" },
    ],
    example: `public class AuthFilter implements Filter {
    public Response doFilter(Request req, FilterChain chain) {
        if (Sessions.from(req).isPresent()) return chain.next(req);
        return Response.redirect("/login");   // short-circuit: controller never runs
    }
}`,
  },
  {
    name: "RouteRegistry",
    layer: "C",
    kind: "class",
    internal: true,
    purpose: "Scans @Controller classes, compiles route patterns, matches requests. You use it via Server.",
    fields: [
      { sig: "routes : List<Route>", desc: "all registered routes, specificity-sorted" },
      { sig: "staticFileHandler : StaticFileHandler", desc: "GET fallback for public/" },
    ],
    methods: [
      { sig: "register(vararg classes : Class)", desc: "scan and register controllers" },
      { sig: "dispatch(req : Request) : Response", desc: "match a route, run filters, invoke handler" },
      { sig: "setNotFoundHandler(handler)", desc: "custom 404" },
      { sig: "setErrorHandler(handler)", desc: "custom 500" },
    ],
    example: `// Internal machinery: configured through Server, not directly:
server.registerControllers(UserController.class);`,
  },
  {
    name: "Route",
    layer: "C",
    kind: "class",
    internal: true,
    purpose: "One endpoint: method + compiled path pattern + handler + filters.",
    fields: [
      { sig: "httpMethod / pathPattern / paramNames", desc: "matching data" },
      { sig: "controllerInstance / targetMethod / filters", desc: "invocation data" },
    ],
    methods: [
      { sig: "matches(method, path) : boolean", desc: "method + path check" },
      { sig: "extractPathParams(path) : Map<String, String>", desc: "/posts/:id -> {id: 42}" },
    ],
    example: `// Internal machinery: created by RouteRegistry during @Controller scanning.`,
  },
  {
    name: "FilterChain",
    layer: "C",
    kind: "class",
    internal: true,
    purpose: "Runs filters in registration order, then invokes the controller. Fresh per request.",
    fields: [
      { sig: "index : int", desc: "position in the filter list" },
      { sig: "errorHandler : BiFunction", desc: "wraps controller/filter failures" },
    ],
    methods: [
      { sig: "next(req : Request) : Response", desc: "advance to the next filter or the controller" },
    ],
    example: `// Internal machinery: filters receive it as their second argument.`,
  },
  {
    name: "StaticFileHandler",
    layer: "C",
    kind: "class",
    internal: true,
    purpose: "Serves public/ for unmatched GETs, with MIME types and traversal protection.",
    fields: [
      { sig: "publicDir : String", desc: "defaults to public/ relative to the working directory" },
    ],
    methods: [
      { sig: "serve(requestPath : String) : Response", desc: "file response, or null to trigger 404" },
    ],
    example: `// Internal machinery: put files in public/ and they are served automatically:
// public/css/style.css -> GET /css/style.css`,
  },
];

/* ------------------------------------------------------------------ */
/* M: the model layer                                                 */
/* ------------------------------------------------------------------ */

const M_CLASSES: ClassInfo[] = [
  {
    name: "Model",
    layer: "M",
    kind: "abstract class",
    purpose: "ActiveRecord base class; instances know how to save and delete themselves.",
    extends: "Model<T>",
    fields: [
      { sig: "defaultDb$ : Database", desc: "set once with Model.use(db)" },
    ],
    methods: [
      { sig: "use(db : Database)$", desc: "one-time database setup" },
      { sig: "db()$ : Database", desc: "raw-SQL escape hatch for utility code" },
      { sig: "query(type : Class<T>)$ : Query<T>", desc: "start a fluent query" },
      { sig: "find(type : Class<T>, id)$ : Optional<T>", desc: "SELECT by primary key" },
      { sig: "save() : T", desc: "INSERT when id unset, UPDATE otherwise (manual ids: existence check)" },
      { sig: "delete() : boolean", desc: "DELETE WHERE id = ?" },
    ],
    example: `@Table("users")
public class User extends Model<User> {
    @Id private int id;
    @Required private String username;
    @Required private String password;
    public User() {}
}

User user = new User();
user.setUsername("omar");
user.save();              // INSERT, generated id written back
user.delete();            // DELETE WHERE id = ?`,
  },
  {
    name: "Database",
    layer: "M",
    kind: "class",
    purpose: "Thin JDBC wrapper: bound-parameter SQL in, mapped objects out. One connection per call, always closed.",
    fields: [],
    methods: [
      { sig: "execute(sql, vararg params) : int", desc: "UPDATE/INSERT/DELETE" },
      { sig: "insertAndReturnId(sql, vararg params) : long", desc: "INSERT with generated keys" },
      { sig: "query(sql, mapper : RowMapper<T>, vararg params) : List<T>", desc: "custom row mapping" },
      { sig: "query(sql, type : Class<T>, vararg params) : List<T>", desc: "auto-mapped rows" },
      { sig: "queryOne(sql, type, vararg params) : Optional<T>", desc: "single row" },
      { sig: "save(entity : T) : T", desc: "ORM insert/update driven by EntityMeta" },
      { sig: "delete(entity) : boolean", desc: "ORM delete by @Id" },
      { sig: "findById(type, id) : Optional<T>", desc: "ORM SELECT by id" },
      { sig: "from(type) : Query<T>", desc: "fluent builder entry" },
      { sig: "RowMapper<T>.map(rs : ResultSet) : T", desc: "functional interface; one lambda per query" },
    ],
    example: `// raw SQL with a row-mapper lambda (the escape hatch below the ORM):
List<VoteTally> rows = db.query(
    "SELECT post_id, SUM(CASE WHEN value = 1 THEN 1 ELSE 0 END) "
        + "FROM votes WHERE post_id = ? GROUP BY post_id",
    rs -> new VoteTally(rs.getInt(1), rs.getInt(2)),
    postId);`,
  },
  {
    name: "Query",
    layer: "M",
    kind: "class",
    purpose: "Fluent query builder; conditions accumulate, nothing runs until a terminal call.",
    fields: [
      { sig: "selectColumns : String = *", desc: "projection" },
      { sig: "whereClauses / params / orderClauses", desc: "accumulated parts" },
    ],
    methods: [
      { sig: "select(vararg columns)", desc: "projection" },
      { sig: "where(column, value) : Query", desc: "= shorthand" },
      { sig: "where(column, operator, value) : Query", desc: "= != <> < <= > >= LIKE" },
      { sig: "whereIn(column, values) / whereNull(column) / whereNotNull(column)", desc: "compound conditions" },
      { sig: "orderBy / orderByDesc(column)", desc: "sorting (chained)" },
      { sig: "limit(n) / offset(n)", desc: "windowing" },
      { sig: "get() : List<T>", desc: "run it" },
      { sig: "first() : Optional<T>", desc: "limit 1" },
      { sig: "count() : long / exists() : boolean", desc: "aggregates" },
      { sig: "delete() : boolean", desc: "DELETE with the accumulated WHERE" },
    ],
    example: `List<User> matches = Model.query(User.class)
    .where("username", "LIKE", "a%")
    .whereNotNull("password")
    .orderByDesc("id")
    .limit(10)
    .get();`,
  },
  {
    name: "Mapper",
    layer: "M",
    kind: "utility",
    purpose: "Two mapping directions over one shared metadata cache: ResultSet rows and form params.",
    fields: [],
    methods: [
      { sig: "row(rs : ResultSet, type : Class<T>)$ : T", desc: "hydrate from a query result" },
      { sig: "bind(type : Class<T>, params : Map)$ : T", desc: "hydrate from form data; validates @Required; never sets @Id" },
      { sig: "BindException", desc: "thrown on missing required fields or unparseable values" },
    ],
    example: `@Post("/")
public Response create(Request req) {
    Post post = Mapper.bind(Post.class, req.getBodyParams()); // @Required validated
    post.setUserId(userId(req));                              // ownership from the session
    post.save();
    return Response.redirect("/feed");
}`,
  },
  {
    name: "Schema",
    layer: "M",
    kind: "class",
    purpose: "Fluent CREATE TABLE builder; tables defined in Java, no SQL migration files.",
    fields: [],
    methods: [
      { sig: "createTableIfNotExists(name, lambda) : void", desc: "idempotent table creation" },
      { sig: "createTable(name, lambda) : void", desc: "strict creation" },
      { sig: "dropTable / dropTableIfExists(name)", desc: "DDL cleanup" },
      { sig: "t.id() / t.string() / t.integer() / t.text() / t.bool() / t.timestamp()", desc: "column types" },
      { sig: "column.notNull() / .unique() / .defaultValue(v)", desc: "modifiers, chainable" },
      { sig: "t.foreignKey(col, refTable, refCol) / t.index(col)", desc: "constraints and indexes" },
    ],
    example: `new Schema(db).createTableIfNotExists("users", t -> {
    t.id();
    t.string("username").notNull().unique();
    t.string("password").notNull();
});`,
  },
  {
    name: "NamingUtils",
    layer: "M",
    kind: "utility",
    purpose: "The naming convention: camelCase to snake_case, plus identifier safety checks.",
    fields: [],
    methods: [
      { sig: "toSnakeCase(input)$ : String", desc: "userId -> user_id" },
      { sig: "isSafeIdentifier(input)$ : boolean", desc: "whitelist check against SQL injection" },
    ],
    example: `NamingUtils.toSnakeCase("userId");   // "user_id"
NamingUtils.isSafeIdentifier("user_id");  // true
NamingUtils.isSafeIdentifier("user; DROP"); // false`,
  },
  {
    name: "SaveHook",
    layer: "M",
    kind: "interface",
    purpose: "Optional beforeSave/afterSave callbacks, Mongoose-style.",
    fields: [],
    methods: [
      { sig: "beforeSave() : void", desc: "runs before every insert/update" },
      { sig: "afterSave() : void", desc: "runs after" },
    ],
    example: `public class Audited extends Model<Audited> implements SaveHook {
    public void beforeSave() {
        this.updatedAt = LocalDateTime.now().toString();
    }
}`,
  },
  {
    name: "EntityMeta",
    layer: "M",
    kind: "class",
    internal: true,
    purpose: "Scans a model class once (table name, @Id, columns) and caches it: the single source of reflection metadata.",
    fields: [
      { sig: "tableName / idField / autoIncrement / regularFields", desc: "cached per class" },
    ],
    methods: [
      { sig: "of(type)$ : EntityMeta", desc: "cached factory" },
      { sig: "getIdValue / setIdValue / getFieldValue", desc: "reflective access" },
    ],
    example: `// Internal machinery: EntityMeta.of(User.class) is called by Database, Query and Mapper.`,
  },
  {
    name: "DatabaseException",
    layer: "M",
    kind: "class",
    internal: true,
    purpose: "Unchecked exception wrapping every SQLException, with the offending SQL attached.",
    fields: [],
    methods: [
      { sig: "DatabaseException(message : String, cause : Throwable)", desc: "fail-loud runtime error" },
    ],
    example: `// thrown automatically; controllers may catch it to return a 500 response`,
  },
];

/* ------------------------------------------------------------------ */
/* V: the view layer                                                   */
/* ------------------------------------------------------------------ */

const V_CLASSES: ClassInfo[] = [
  {
    name: "Transpiler",
    layer: "V",
    kind: "class",
    purpose: "The view pipeline entry point: source text -> Lexer -> Parser -> Resolver -> HTML string.",
    fields: [
      { sig: "MAX_FILE_SIZE_BYTES : long = 16 MiB", desc: "template size cap" },
    ],
    methods: [
      { sig: "fromFile(path : Path)$ : Transpiler", desc: "load a .shava file" },
      { sig: "fromFile(path : Path, globals : Map)$ : Transpiler", desc: "load with Java-side globals seeded into the template" },
      { sig: "transpile()$ : String", desc: "run the pipeline (lex, parse, resolve) and return HTML" },
      { sig: "write(path)$ : void", desc: "transpile and write to a file" },
    ],
    example: `// the framework bridge (Response.shava):
Transpiler transpiler = Transpiler.fromFile(
    Path.of("views", "welcome.shava"),
    Map.of("users", 2, "posts", 3));
return Response.html(transpiler.transpile());`,
  },
  {
    name: "Main",
    layer: "V",
    kind: "utility",
    purpose: "Command-line transpiler: each .shava argument becomes out/<name>.html.",
    fields: [],
    methods: [
      { sig: "main(vararg files : String)$ : void", desc: "transpile files to HTML on disk" },
    ],
    example: `java -cp framework/target/classes com.framework.view.Main page.shava
# -> out/page.html`,
  },
  {
    name: "Lexer",
    layer: "V",
    kind: "abstract class",
    internal: true,
    purpose: "Scanner base: collects tokens plus every lex error (line and column) before parsing starts.",
    fields: [
      { sig: "tokens / lexErrors : List", desc: "accumulated output" },
    ],
    methods: [
      { sig: "lex() : LexList", desc: "abstract; the concrete scanner implements it" },
      { sig: "lexNumber / lexString / lexIdentifier", desc: "protected scanning helpers" },
      { sig: "addLexError(type, message)", desc: "records line and column" },
    ],
    example: `// keywords: if elif else for while return yield fn
//           str int double bool void true false`,
  },
  {
    name: "CLexer",
    layer: "V",
    kind: "class",
    internal: true,
    purpose: "The concrete scanner: C-style operators, single-quoted strings, // comments, # tags.",
    fields: [],
    methods: [
      { sig: "lex() : LexList", desc: "tokenize the whole source" },
    ],
    example: `// strings are single-quoted: str s = 'yes';
// operators: + += - -= * / ** ! && || == != > >= < <=`,
  },
  {
    name: "Token",
    layer: "V",
    kind: "utility",
    internal: true,
    purpose: "Token model: TokenType, VarType (STRING/INT/DOUBLE/BOOL/VOID), LexError (line, col), LexList.",
    fields: [
      { sig: "Token record : type, lexeme, line", desc: "one token" },
      { sig: "LexError record : error, message, line, col", desc: "all errors reported together" },
    ],
    methods: [],
    example: `enum VarType { STRING, INT, DOUBLE, BOOL, VOID }`,
  },
  {
    name: "AST",
    layer: "V",
    kind: "utility",
    internal: true,
    purpose: "Sealed syntax tree: expressions and statements, including the #tag nodes.",
    fields: [
      { sig: "Expr = Literal | Variable | Unary | Binary | Cast | Call", desc: "sealed interface" },
      { sig: "Stmt = Declaration | FunctionDeclaration | Assignment | Block | If | While | Return | Yield | VoidTag | BlockTag | Call", desc: "sealed interface" },
      { sig: "VoidTag / BlockTag record : name, attributes", desc: "HTML elements (#br vs #div { })" },
    ],
    methods: [],
    example: `// for-loops are desugared into init + while at parse time
// Call implements both Expr and Stmt`,
  },
  {
    name: "Parser",
    layer: "V",
    kind: "class",
    internal: true,
    purpose: "Recursive-descent parser with a full operator-precedence chain; throws on the first syntax error.",
    fields: [
      { sig: "VoidTags : Map", desc: "the 13 HTML void tags (#br, #img, ...)" },
    ],
    methods: [
      { sig: "parse() : List<Stmt>", desc: "whole program; functions only at top level" },
      { sig: "expression() : Expr", desc: "precedence: || && | & ! == comparisons + - * / unary ** casts" },
      { sig: "tagStatement() : Stmt", desc: "#tag(attrs) { body } -> BlockTag or VoidTag" },
      { sig: "forStatement() : Block", desc: "desugars to init + while" },
    ],
    example: `#h1(class: 'title') {
    yield 'Hello ' + name.to_str();
}`,
  },
  {
    name: "Resolver",
    layer: "V",
    kind: "class",
    internal: true,
    purpose: "The interpreter: executes the AST and renders HTML. Globals seeded from Java; yield unwinds to the enclosing tag via a Signal.",
    fields: [
      { sig: "variables / functions : Map", desc: "template scope" },
      { sig: "depth : int", desc: "indentation for nested tags" },
    ],
    methods: [
      { sig: "resolve() : String", desc: "execute everything, return the HTML document" },
      { sig: "eval(expr : Expr) : Object", desc: "literals, variables, operators, casts, calls" },
      { sig: "callFunction(call : Call) : Object", desc: "param scopes saved and restored" },
      { sig: "openTag(name, attributes)", desc: "attribute values are HTML-escaped" },
    ],
    example: `// globals come from Java:
new Resolver(stmts, Map.of("users", 2));
// template: yield users.to_str();  ->  2`,
  },
  {
    name: "Language",
    layer: "V",
    kind: "language guide",
    purpose: "The .shava template language: C-style logic where HTML elements are first-class statements and yield emits output.",
    fields: [
      { sig: "int x = 5; double y = 3.0; bool z = true; str a = 'abc';", desc: "typed declarations; strings are single-quoted" },
      { sig: "int fn name(int p1, str p2) { ... }", desc: "functions, top level only; void fn for no return" },
      { sig: "if (...) { } elif (...) { } else { }", desc: "conditionals" },
      { sig: "for (int i = 0; i < 5; i += 1) { } / while (...) { }", desc: "loops" },
      { sig: "#tag(class: 'x') { yield 'text'; }", desc: "HTML elements; void tags (#br, #img...) take no body" },
      { sig: "x.to_str() / y.to_int() / n.to_double()", desc: "casts" },
      { sig: "yield expression;", desc: "emit text into the enclosing tag (HTML-escaped)" },
      { sig: "// comment", desc: "line comments" },
      { sig: "operators", desc: "|| && | & ! == != > >= < <= + - * / ** (that precedence order)" },
    ],
    methods: [
      { sig: "known limitation", desc: "no lists or object access yet: the feed page cannot iterate model data from a template (scalars only, e.g. counts)" },
      { sig: "known limitation", desc: "to_int only casts from double; attribute values must be str; scope is global (only function params are restored after calls)" },
    ],
    example: `// shavabook/views/welcome.shava (excerpt): rendered live by the framework
#div(class: "stats") {
    #span(class: "stat") {
        #b() { yield users.to_str(); }
        yield ' users';
    }
    if (posts == 0) {
        #p(class: "hint") { yield 'The feed is empty.'; }
    }
}`,
  },
];

/* ------------------------------------------------------------------ */

export const LAYERS: Layer[] = [
  {
    id: "C",
    name: "Controller layer",
    color: "#58a6ff",
    tagline: "HTTP, routing, middleware, sessions: the C in MVC.",
    classes: C_CLASSES,
  },
  {
    id: "M",
    name: "Model layer",
    color: "#3fb950",
    tagline: "ActiveRecord models, fluent queries, schema builder: the M in MVC.",
    classes: M_CLASSES,
  },
  {
    id: "V",
    name: "View layer",
    color: "#f5f467",
    tagline: "A compiled template language with C-style logic, executed by a tree-walking interpreter.",
    classes: V_CLASSES,
  },
];

export function findClass(layerId: string, className: string): ClassInfo | undefined {
  const layer = LAYERS.find((l) => l.id.toLowerCase() === layerId.toLowerCase());
  return layer?.classes.find((c) => c.name.toLowerCase() === className.toLowerCase());
}

export const GITHUB_URL = "https://github.com/Omar-Afifi-Salama/SHAva";
