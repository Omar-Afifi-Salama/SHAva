// Builds presentation/SHAva_Technical_Report.docx
const fs = require("fs");
const sharp = require("sharp");
const {
  Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType,
  Table, TableRow, TableCell, WidthType, ShadingType, ImageRun, BorderStyle,
  LevelFormat, PageBreak, VerticalAlign,
} = require("docx");

const OUT = "/home/omar/Coding/SHAva/presentation/SHAva_Technical_Report.docx";
const R = "/home/omar/Coding/SHAva/presentation/assets/report";
const A = "/home/omar/Coding/SHAva/presentation/assets";

const FONT = "Arial";
const MONO = "Courier New";
const CW = 9026; // content width in DXA (A4, 1in margins)
const ACCENT = "A3870C";
const TEXT = "1A1F27";
const MUTED = "5C6672";
const CODE_BG = "F6F8FA";
const TABLE_HDR = "EEF1F5";

function p(text, opts = {}) {
  const runs = Array.isArray(text) ? text : [{ text }];
  return new Paragraph({
    spacing: { after: opts.after ?? 160, line: 300 },
    alignment: opts.align,
    children: runs.map(r => new TextRun({
      text: r.text,
      font: r.font || FONT,
      size: r.size || 22,
      bold: r.bold || false,
      italics: r.italics || false,
      color: r.color || TEXT,
    })),
    ...(opts.extra || {}),
  });
}

function heading(text, level) {
  const map = {
    1: { heading: HeadingLevel.HEADING_1, size: 32, before: 320, after: 180 },
    2: { heading: HeadingLevel.HEADING_2, size: 26, before: 260, after: 140 },
    3: { heading: HeadingLevel.HEADING_3, size: 23, before: 220, after: 120 },
  }[level];
  return new Paragraph({
    heading: map.heading,
    spacing: { before: map.before, after: map.after },
    keepNext: true,
    children: [new TextRun({ text, font: FONT, size: map.size, bold: true, color: TEXT })],
  });
}

const bullet = (text, level = 0) => new Paragraph({
  numbering: { reference: "bul", level },
  spacing: { after: 80, line: 290 },
  children: (Array.isArray(text) ? text : [{ text }]).map(r => new TextRun({
    text: r.text, font: r.font || FONT, size: r.size || 22, bold: r.bold || false,
    color: r.color || TEXT,
  })),
});

function code(lines) {
  const cell = new TableCell({
    width: { size: CW, type: WidthType.DXA },
    shading: { type: ShadingType.CLEAR, fill: CODE_BG },
    margins: { top: 120, bottom: 120, left: 160, right: 160 },
    borders: {
      top: { style: BorderStyle.SINGLE, size: 2, color: "E4E8EE" },
      bottom: { style: BorderStyle.SINGLE, size: 2, color: "E4E8EE" },
      left: { style: BorderStyle.SINGLE, size: 2, color: "E4E8EE" },
      right: { style: BorderStyle.SINGLE, size: 2, color: "E4E8EE" },
    },
    children: lines.map(l => new Paragraph({
      spacing: { after: 0, line: 260 },
      children: [new TextRun({ text: l.length ? l : " ", font: MONO, size: 18, color: TEXT })],
    })),
  });
  return new Table({
    width: { size: CW, type: WidthType.DXA },
    columnWidths: [CW],
    rows: [new TableRow({ children: [cell] })],
  });
}

const spacer = () => new Paragraph({ spacing: { after: 120 }, children: [] });

function tbl(headers, rows, widths, opts = {}) {
  const total = widths.reduce((a, b) => a + b, 0);
  const scale = CW / total;
  const w = widths.map(x => Math.round(x * scale));
  const mk = (text, isHdr, fill, w) => new TableCell({
    width: { size: w, type: WidthType.DXA },
    shading: fill ? { type: ShadingType.CLEAR, fill } : undefined,
    margins: { top: 80, bottom: 80, left: 110, right: 110 },
    verticalAlign: VerticalAlign.CENTER,
    children: [new Paragraph({
      spacing: { after: 0, line: 260 },
      children: (Array.isArray(text) ? text : [{ text: String(text) }]).map(r => new TextRun({
        text: r.text, font: r.font || FONT, size: r.size || 19,
        bold: isHdr || r.bold || false, color: r.color || TEXT,
      })),
    })],
  });
  return new Table({
    width: { size: CW, type: WidthType.DXA },
    columnWidths: w,
    rows: [
      new TableRow({
        tableHeader: true,
        children: headers.map((h, i) => mk(h, true, TABLE_HDR, w[i])),
      }),
      ...rows.map(r => new TableRow({ children: r.map((c, i) => mk(c, false, undefined, w[i])) })),
    ],
  });
}

const monoRun = t => ({ text: t, font: MONO, size: 18 });

async function figure(file, caption, maxW = 620, maxH = 780) {
  const meta = await sharp(file).metadata();
  const cssW = meta.width / 3, cssH = meta.height / 3;
  let scale = Math.min(maxW / cssW, maxH / cssH, 1);
  const w = Math.round(cssW * scale), h = Math.round(cssH * scale);
  return [
    new Paragraph({
      alignment: AlignmentType.CENTER,
      spacing: { before: 120, after: 40 },
      children: [new ImageRun({
        data: fs.readFileSync(file),
        type: "png",
        transformation: { width: w, height: h },
      })],
    }),
    new Paragraph({
      alignment: AlignmentType.CENTER,
      spacing: { after: 220 },
      children: [new TextRun({ text: caption, font: FONT, size: 18, color: MUTED, italics: true })],
    }),
  ];
}

const children = [];
async function main() {

/* ------------------------------ cover ------------------------------ */
children.push(
  new Paragraph({ spacing: { before: 2200 }, children: [] }),
  p([{ text: "SHAva", size: 72, bold: true }], { align: AlignmentType.CENTER, after: 60 }),
  p("An Express.js-style web framework for Java", { align: AlignmentType.CENTER, after: 40 }),
  p([{ text: "Technical Report", color: MUTED, size: 26 }], { align: AlignmentType.CENTER, after: 900 }),
  p([{ text: "Omar Afifi", bold: true }, { text: "        Student ID: __________________", color: MUTED }], { align: AlignmentType.CENTER, after: 60 }),
  p([{ text: "George Onsy", bold: true }, { text: "        Student ID: __________________", color: MUTED }], { align: AlignmentType.CENTER, after: 500 }),
  p("Course: Object-Oriented Programming with Java", { align: AlignmentType.CENTER, after: 40 }),
  p("Instructor: Dr. Shady Zahran", { align: AlignmentType.CENTER, after: 40 }),
  p("December 2026", { align: AlignmentType.CENTER, after: 40 }),
  new Paragraph({ children: [new PageBreak()] }),
);

/* ------------------------------ 1 abstract ------------------------------ */
children.push(
  heading("1. Abstract", 1),
  p("SHAva is a small web framework for Java, written as our Object-Oriented Programming course project. It bundles three layers behind one dependency: annotation-driven controllers and middleware on the JDK's built-in HTTP server, a Mongoose-style mini-ORM over JDBC with validation and a fluent query builder, and a template language called .shava with its own lexer, parser and interpreter. A two-module Maven build separates the framework from SHAvaBook, a social-feed application that exercises every feature of the framework end to end. The project leans on the parts of Java 21 we consider the point of the course: interfaces, inheritance, polymorphism and composition, plus records, sealed interfaces, pattern matching and virtual threads where they genuinely help. A JUnit suite of 45 tests covers the risky core, and the app is verified manually through a seeded demo."),
);

/* ------------------------------ 2 problem ------------------------------ */
children.push(
  heading("2. Problem statement and motivation", 1),
  p("Every small Java project we wrote before this one started the same way: a main method, some manual request handling or a menu loop, hand-built SQL strings, and duplicated glue for parsing input, validating it and printing errors. None of that code models the problem; it models the platform. Meanwhile, developers in other ecosystems work differently. Express.js gave JavaScript a router you can read at a glance, Mongoose made persistence feel like ordinary objects, and their users ship faster because the boring parts are someone else's problem."),
  p("Java has frameworks for this, led by Spring. But Spring is a large platform with its own container, configuration model and startup machinery. For a course-sized application, most of that weight is not doing the work of teaching anything; it is being configured. The gap we wanted to fill was the one in between: a framework small enough to read completely, yet opinionated enough that an application on top of it contains no plumbing at all."),
  p("So we set the project up as two artifacts. The first is "),
  p([{ text: "the framework itself", bold: true }, { text: ": a library, " }, monoRun("com.framework:shava"), { text: ", that other code can depend on. The second is " }, { text: "SHAvaBook", bold: true }, { text: ", a working social feed built entirely on the framework, which doubles as the proof that the API is usable and as our demo for the oral discussion." }]),
  p("The audience is other students and course-sized projects: anyone who wants HTTP routing, persistence, validation and templates in Java without adopting a platform."),
);

/* ------------------------------ 3 requirements ------------------------------ */
children.push(
  heading("3. Requirements", 1),
  heading("3.1 Functional requirements, framework", 2),
  bullet("Route HTTP requests to controller methods selected by annotations, with path parameters such as :id extracted into the request."),
  bullet("Run middleware filters before controllers, attached at class or method level, and let them short-circuit."),
  bullet("Serve static files from a public directory as a fallback for unmatched GET requests."),
  bullet("Parse requests once into a Request object covering path, query, form body, cookies, headers and a raw body for JSON."),
  bullet("Provide Response factories for HTML, plain text, JSON, redirects, errors and .shava templates."),
  bullet("Manage cookie sessions with expiry and cleanup."),
  bullet("Persist annotated classes to a relational database: insert, update, delete, find and a fluent query builder."),
  bullet("Validate form data against @Required fields and coerce form strings into typed fields."),
  bullet("Create and drop tables through a schema builder."),
  bullet("Render .shava templates to escaped HTML, seeded with globals from Java, and build static sites from the same language through a CLI."),
  bullet("Log every request with method, path, status, duration and size."),
  heading("3.2 Functional requirements, SHAvaBook", 2),
  bullet("Register an account and log in and out with sessions."),
  bullet("Publish posts, read a reverse-chronological feed, comment on posts."),
  bullet("Toggle like and dislike votes, one vote per user per post, switchable in either direction."),
  bullet("Delete your own post, cascading to its comments and votes."),
  bullet("Expose the same actions as a JSON API for programmatic clients."),
  bullet("Seed demo users and content idempotently on startup."),
  heading("3.3 Non-functional requirements", 2),
  bullet([{ text: "Performance: ", bold: true }, { text: "virtual threads per request with a bounded concurrency limit (503 when saturated), reflection metadata parsed once and cached, prepared statements for every query." }]),
  bullet([{ text: "Security: ", bold: true }, { text: "SQL values always bound as parameters, identifiers validated by a whitelist regex, HTML output escaped by default, HttpOnly SameSite session cookies, a path-traversal guard on static files, a 10 MiB request-body cap." }]),
  bullet([{ text: "Reliability: ", bold: true }, { text: "a configured error handler catches everything a controller throws; startup fails fast on bad routes, missing @Id fields or invalid identifiers; seeding is idempotent." }]),
  bullet([{ text: "Usability: ", bold: true }, { text: "the framework's public API should fit on one screen per layer, and the log line for a request should read like a sentence." }]),
  bullet([{ text: "Maintainability: ", bold: true }, { text: "two Maven modules with strict layering, packages by responsibility, and tests over the logic that can fail silently." }]),
);

/* ------------------------------ 4 use cases ------------------------------ */
children.push(
  heading("4. Use cases", 1),
  p("Three actors matter. A visitor can open the welcome page, create an account and log in. A logged-in member reads the feed, publishes posts, comments and votes, and can delete only their own posts. The third actor is the developer who uses SHAva as a library: their goals are served by the framework's own use cases, rendering a template, binding form data to a model, persisting an entity, which the app's use cases include."),
  ...(await figure(R + "/usecase.png", "Figure 1: use case diagram. The developer actor uses the framework directly; app-level use cases depend on framework-level ones.")),
);

/* ------------------------------ 5 UML ------------------------------ */
children.push(
  heading("5. UML design", 1),
  p("The diagrams in this section are generated from the current code, one figure per layer for the complete classes, plus behavioral diagrams for the scenarios the examiners are most likely to walk through with us. Full-resolution versions of every figure live in presentation/assets/report/."),
  heading("5.1 Package and component structure", 2),
  p("The framework is split by responsibility, and the demo depends on it without any circular references. The annotations package is deliberately shared: it is the contract both the web layer (routing annotations) and the data layer (persistence annotations) speak."),
  ...(await figure(R + "/packages.png", "Figure 2: packages and dependencies. The demo module sits entirely on top of the framework.", 640, 320)),
  heading("5.2 The model layer, class diagram", 2),
  p("Model<T extends Model<T>> is the abstract base every entity extends; the self-referencing generic lets save() return the concrete type rather than Model. Database is the JDBC facade: it owns the SQL, decides insert versus update by inspecting the id, and delegates row mapping to Mapper through the RowMapper<T> strategy interface. EntityMeta is the cached reflection metadata that both Database and Mapper consume, and Query<T> assembles SQL through a whitelist of operators and sanitized identifiers. SaveHook is an interface with default methods, so an entity only implements the hooks it needs."),
  ...(await figure(R + "/class-M.png", "Figure 3: complete class diagram of the model layer (data and annotations.data packages).")),
  heading("5.3 The web layer, class diagram", 2),
  p("Server wraps the JDK's HttpServer and hides every detail of HttpExchange, including body caps, semaphore admission and the fan-out of Set-Cookie headers. RouteRegistry discovers controllers by annotation at startup, compiles each path pattern to a regex, sorts routes by specificity, and answers 405, static files and 404 for everything that does not match. FilterChain is the only piece that touches the controller method, by reflection, which is also what keeps the server independent of any concrete controller."),
  ...(await figure(R + "/class-C.png", "Figure 4: complete class diagram of the web layer (http, routing, filters and annotations.http).")),
  heading("5.4 The view layer, class diagram", 2),
  p("The view layer is a textbook compiler front end: Transpiler drives the pipeline, the abstract Lexer with its CLexer implementation tokenizes, Parser builds an AST of sealed Expr and Stmt interfaces implemented by records, and Resolver walks the tree and renders HTML into a StringBuilder. All lex errors are collected in one pass and reported with line and column, so a template with five mistakes shows all five."),
  ...(await figure(R + "/class-V.png", "Figure 5: complete class diagram of the view layer.")),
  heading("5.5 Sequence: login", 2),
  p("This is the scenario that touches the most of the framework at once: routing, a filter chain, a model query, sessions and a redirect. The alternative flow for wrong credentials is a redirect that carries the error flag, which the login template renders as a banner."),
  ...(await figure(R + "/sequence-login.png", "Figure 6: sequence diagram, logging in. The alt fragment covers the wrong-password branch.")),
  heading("5.6 Sequence: binding and saving", 2),
  p("The save path shows how validation, reflection and SQL assembly cooperate. Mapper.bind throws BindException before any SQL runs when a @Required field is blank, and Database.save decides between INSERT and UPDATE by checking whether the id is unset (for auto-increment tables) or already exists (for manual ids)."),
  ...(await figure(R + "/sequence-save.png", "Figure 7: sequence diagram, binding form data and saving the entity.")),
  heading("5.7 State: the session lifecycle", 2),
  p("A session is born with Sessions.start(), lives as long as its cookie is presented before the seven-day TTL, and leaves the map either through logout or expiry, with sweep() pruning stale entries in the background of ordinary requests."),
  ...(await figure(R + "/state-session.png", "Figure 8: state diagram of a session.")),
  heading("5.8 Activity: handling one request", 2),
  p("Every decision the server makes on a request is in this workflow: admission control, body cap, route matching with the method check, the static-file fallback, and the final response write. The two failure exits that matter, 503 and 413, are decisions, not crashes."),
  ...(await figure(R + "/activity-request.png", "Figure 9: activity diagram of one request through the server.")),
  heading("5.9 ER diagram", 2),
  p("The demo persists to SQLite through the framework. Each entity is one table with an auto-increment id; votes are unique per user and post in practice (the controller updates or clears an existing vote rather than inserting a second one), and deleting a post cascades in application code by deleting its comments and votes first."),
  ...(await figure(R + "/er.png", "Figure 10: ER diagram of the SHAvaBook schema.")),
);

/* ------------------------------ 6 OOP ------------------------------ */
children.push(
  heading("6. OOP design explanation", 1),
  p("Each required concept, where it appears, and what it buys us."),
  tbl(
    ["Concept", "Where it appears", "Benefit"],
    [
      ["Classes and objects", [ { text: "38 framework classes plus 13 demo classes, named after the thing they model: " }, monoRun("Server"), { text: ", " }, monoRun("Query"), { text: ", " }, monoRun("Session"), { text: ", " }, monoRun("Post") ], "Each responsibility has one home; nothing is a god class."],
      ["Encapsulation", [ { text: "Private fields with controlled access in " }, monoRun("Route"), { text: ", " }, monoRun("Request"), { text: ", " }, monoRun("Response"), { text: "; private constructors in " }, monoRun("Mapper"), { text: " and " }, monoRun("Sessions") ], "State can only change through the API the class controls; utility classes cannot be instantiated."],
      ["Inheritance", [ monoRun("Model<T extends Model<T>"), { text: " (abstract) and " }, monoRun("abstract Lexer"), { text: " extended by " }, monoRun("CLexer") ], "Shared behavior lives once in the parent; every entity and lexer specializes it."],
      ["Polymorphism", [ monoRun("FilterChain.next()"), { text: " dispatches any " }, monoRun("Filter"), { text: "; " }, monoRun("instanceof SaveHook hook"), { text: " pattern matching fires hooks; sealed " }, monoRun("switch"), { text: " over Expr/Stmt" } ], "New middleware, hooks or AST nodes work without changing the dispatcher."],
      ["Abstraction", [ { text: "Interfaces " }, monoRun("Filter"), { text: ", " }, monoRun("RowMapper<T>"), { text: ", " }, monoRun("SaveHook"), { text: "; sealed interfaces " }, monoRun("Expr"), { text: " and " }, monoRun("Stmt") ], "Callers depend on contracts. The sealed AST makes illegal states unrepresentable and switches exhaustive."],
      ["Composition", [ monoRun("Server"), { text: " has a " }, monoRun("RouteRegistry"), { text: " which has " }, monoRun("Route"), { text: "s and " }, monoRun("Filter"), { text: "s; " }, monoRun("Database"), { text: " wraps any " }, monoRun("DataSource") ], "Chosen over inheritance wherever the relationship is has-a: a server is not a registry, it owns one."],
      ["Exception handling", [ monoRun("DatabaseException"), { text: ", " }, monoRun("Mapper.BindException"), { text: ", " }, monoRun("Resolver.Signal"), { text: "; try-with-resources in every JDBC path" } ], "Each failure mode is named and catchable; resources never leak; the Signal exception unwinds yield cleanly inside the interpreter."],
      ["Collections and generics", [ monoRun("Query<T>"), { text: ", " }, monoRun("RowMapper<T>"), { text: ", " }, monoRun("ConcurrentHashMap"), { text: " caches, immutable " }, monoRun("Map.of"), { text: " constant tables, streams in parsing" } ], "Generics keep the ORM type-safe end to end; concurrent maps let caches be shared safely."],
      ["Persistence", [ { text: "JDBC over any " }, monoRun("DataSource"), { text: "; SQLite file for the demo; schema builder for DDL" } ], "Data survives restarts; the storage engine is a pluggable detail."],
      ["Reflection and annotations", [ monoRun("EntityMeta"), { text: " and " }, monoRun("Mapper"), { text: " read @Table/@Id/@Required; RouteRegistry instantiates controllers and invokes methods" } ], "The declarative API (annotations) is impossible without it, and everything reflective is cached."],
      ["Modern Java", [ { text: "Records for value objects (" }, monoRun("Route"), { text: ", " }, monoRun("Token"), { text: ", " }, monoRun("Column"), { text: "), sealed interfaces, pattern switch, text blocks, virtual threads" } ], "Less code for the same meaning, and the compiler enforces the sealed contract."],
      ["Design pattern (MVC)", [ { text: "The three packages map to M, V and C; SHAvaBook plugs into all three" } ], "Separation of concerns the examiner can verify by package."],
    ],
    [1700, 4400, 2900],
  ),
);

/* ------------------------------ 7 patterns ------------------------------ */
children.push(
  heading("7. Design patterns and decisions", 1),
  heading("7.1 Patterns in use", 2),
  tbl(
    ["Pattern", "Where", "Problem it solves"],
    [
      ["MVC", "The package layout; the demo's controllers, models and .shava views", "Keeps rendering, domain state and request handling from tangling."],
      ["Facade", [ monoRun("Server"), { text: " over HttpExchange; " }, monoRun("Database"), { text: " over JDBC; " }, monoRun("Transpiler"), { text: " over the pipeline" } ], "One small entry point per subsystem instead of leaking its internals."],
      ["Chain of Responsibility", [ monoRun("Filter"), { text: " and " }, monoRun("FilterChain.next()"), { text: "; " }, monoRun("Logging"), { text: " and the demo's " }, monoRun("AuthFilter") ], "Middleware can be added, removed or short-circuit without the server knowing any of them."],
      ["Registry", [ monoRun("RouteRegistry"), { text: "; " }, monoRun("EntityMeta.CACHE"), { text: "; " }, monoRun("Sessions.STORE") ], "Lookup by key (path, class, token) with the collection owned in one place."],
      ["Builder", [ monoRun("Schema.TableBuilder"), { text: ", " }, monoRun("Query<T>"), { text: ", " }, monoRun("Schema.Column"), { text: " (immutable copies)" } ], "SQL assembled step by step, validated at each step, never by string concatenation in user code."],
      ["Strategy", [ monoRun("Database.RowMapper<T>"), { text: ", used as lambdas (the vote tally in the demo)" } ], "Row mapping varies per query; the strategy keeps Database generic."],
      ["Interpreter", [ monoRun("Resolver"), { text: " walking the " }, monoRun("Expr"), { text: "/" }, monoRun("Stmt"), { text: " AST" } ], "The .shava language needs an evaluator; the GoF Interpreter pattern is exactly this."],
      ["Observer-like hooks", [ monoRun("SaveHook.beforeSave/afterSave") ], "Lifecycle side effects (timestamps, denormalized counts) without subclassing the ORM."],
    ],
    [1500, 3600, 3900],
  ),
  spacer(),
  heading("7.2 Decisions, and what we rejected", 2),
  tbl(
    ["Decision", "Rejected", "Why"],
    [
      ["The JDK's built-in HttpServer", "Netty, Tomcat, Spring Boot", "Zero dependencies keeps SHAva a library. We also control the whole request path, which is the point of the project."],
      ["A reflection-based ORM", "Annotation processing or code generation", "No build step, no magic in the compiler. The cost, slower first touch per class, is paid once and cached."],
      ["Interpreting templates at runtime", "Compiling .shava to Java classes", "Errors report line and column in a single pass. The CLI still allows static builds, so runtime cost is optional."],
      ["Failing fast at startup", "Permissive configuration", "Duplicate routes, missing @Id fields and bad handler signatures throw before the first request, when they are cheapest to fix."],
      ["Sealed interfaces for the AST", "Open class hierarchy", "The compiler then checks every switch over expressions and statements; adding a node without handling it fails compilation."],
      ["Immutable records for value objects", "Mutable POJOs with setters", "Route, Token, Column and friends are passed everywhere; immutability removes a whole class of aliasing bugs."],
      ["In-memory session store", "Database-backed sessions", "Right for the project's size; persistent sessions are listed as future work with an interface-shaped seam (the STORE map)."],
    ],
    [2300, 2500, 4200],
  ),
);

/* ------------------------------ 8 implementation ------------------------------ */
children.push(
  heading("8. Implementation overview", 1),
  heading("8.1 Project structure", 2),
  tbl(
    ["Module", "Contents", "Depends on"],
    [
      ["framework/ (com.framework:shava)", "http, routing, filters, annotations.http, annotations.data, data, view", "Gson only"],
      ["shavabook/ (com.shavabook:shavabook)", "Main, controllers, models, filters, util, views/*.shava, public/ assets", "shava, sqlite-jdbc, slf4j"],
    ],
    [2600, 4200, 2200],
  ),
  spacer(),
  heading("8.2 The request pipeline", 2),
  p("A request is admitted by a fair semaphore (virtual threads per task underneath), parsed once into a Request, matched against routes sorted by specificity, passed through the filter chain, invoked by reflection, and answered. Wrong method on a matched path answers 405 with an Allow header; unmatched GETs fall through to the static handler, which serves public/ with a path-traversal guard, and finally to the not-found handler."),
  heading("8.3 SQL assembly", 2),
  p("Every identifier a query touches is snake-cased and checked against ^[a-zA-Z_][a-zA-Z0-9_]*$ before it is concatenated; every value is a bound parameter. Operators must come from a whitelist of eight. The builder then emits SELECT, WHERE, ORDER BY, LIMIT and OFFSET in one place, which keeps the SQL readable and injectable-free by construction."),
  heading("8.4 The .shava pipeline", 2),
  p("Transpiler.fromFile reads a template (capped at 16 MiB), the CLexer tokenizes and collects every lexical error with line and column, the Parser builds the AST and desugars for-loops to while-loops, and the Resolver interprets the tree, writing escaped HTML into a StringBuilder. Globals come from Java at Response.shava(view, globals). A second entry point, the view.Main CLI, writes rendered HTML to out/ for static builds."),
  heading("8.5 Data storage", 2),
  p("The app opens a SQLite file (shavabook/shava.db) through the xerial JDBC driver and a SQLiteDataSource. Tables are created with the Schema builder and seeded idempotently (the seed skips if the user omar already exists), so the first run and the fiftieth run behave identically."),
  heading("8.6 Libraries", 2),
  bullet([{ text: "Gson 2.11.0: ", bold: true }, { text: "JSON bodies in Request.jsonBody and responses in Response.json, the framework's only dependency." }]),
  bullet([{ text: "sqlite-jdbc 3.46.1.0: ", bold: true }, { text: "the demo's storage driver (test-scoped in the framework for the persistence tests)." }]),
  bullet([{ text: "JUnit 5.10.2 and Maven Surefire 3.2.5: ", bold: true }, { text: "the test suite behind mvn test." }]),
  bullet([{ text: "slf4j-simple: ", bold: true }, { text: "console logging in the demo module." }]),
);

/* ------------------------------ 9 testing ------------------------------ */
children.push(
  heading("9. Testing", 1),
  p("The suite runs with mvn test: 45 tests in 8 classes, all green, mostly against an in-memory SQLite database created fresh per test so they are independent and repeatable."),
  tbl(
    ["Test class", "Tests", "What it verifies"],
    [
      ["NamingUtilsTest", "5", "snake_case conversion and the identifier whitelist, including injection attempts."],
      ["EntityMetaTest", "5", "table-name resolution (@Table override and default), @Id discovery, the missing-@Id failure, id read/write round-trip."],
      ["MapperTest", "4", "form binding with type coercion, field-name fallback, the @Required BindException, and bad number formats."],
      ["DatabaseTest", "6", "the full entity lifecycle on SQLite: insert with generated key, update keeping the same row, delete, SaveHook firing, and the not-initialized failure."],
      ["QueryTest", "10", "where, orderBy, limit, comparison operators, whereIn, count, exists, first, bulk delete, plus rejection of unknown operators and unsafe identifiers."],
      ["SchemaTest", "4", "table creation that actually works for inserts, foreign-key clauses, and rejection of unsafe or empty definitions."],
      ["RouteTest", "5", "path matching, HEAD handled by GET routes, method-and-path conjunction, named path-param extraction, method casing."],
      ["TranspilerTest", "6", "tag rendering, globals, HTML escaping of values and attributes, if/else branch selection, void tags."],
    ],
    [2200, 900, 5900],
  ),
  spacer(),
  p("Beyond the suite, correctness is enforced by failing fast. Duplicate route patterns, controller methods without exactly one Request parameter, entities without an @Id field, duplicate column mappings and unsafe SQL identifiers all throw at startup or first use, which is where a course project can afford to be strict."),
  p([{ text: "Bugs found and fixed while writing the suite. ", bold: true }, { text: "Two were worth the effort. First, a duplicated boolean branch in Mapper.coerce was dead code and is now removed. Second, the tests exposed how easy it is to persist a helper field by accident: any non-static field becomes a column, so our SaveHook flag in the test entity had to be transient. That behavior is by design (it is what makes the ORM zero-configuration), but the suite now documents it." }]),
  p([{ text: "Manual verification. ", bold: true }, { text: "run_demo.sh builds both modules, seeds the database and serves SHAvaBook on port 3000; we walked the full user journey (register, login, post, comment, vote, switch vote, clear vote, delete post, logout) on every feature change, and the framework's Logging filter made regressions visible in the terminal immediately." }]),
);

/* ------------------------------ 10 user guide ------------------------------ */
children.push(
  heading("10. User guide", 1),
  heading("10.1 Running SHAvaBook", 2),
  code([
    "git clone https://github.com/Omar-Afifi-Salama/SHAva.git && cd SHAva",
    "./run_demo.sh",
    "# builds both modules, seeds data, serves on http://localhost:3000",
  ]),
  spacer(),
  p([{ text: "Log in with " }, monoRun("omar / password123"), { text: " or " }, monoRun("george / password123"), { text: ". To use SHAva as a library, add the dependency and boot it in a main method:" }]),
  code([
    "Database db = new Database(new SQLiteDataSource());",
    "Model.use(db);",
    "",
    "Server server = new Server(3000);",
    "server.registerControllers(UserController.class, PostController.class);",
    "server.start();",
  ]),
  spacer(),
  heading("10.2 The app in screenshots", 2),
  ...(await figure(A + "/02-login-crop.png", "Figure 11: the login and register page.", 400, 300)),
  ...(await figure(A + "/05-feed-hero.png", "Figure 12: the feed, with the composer, posts, votes and comments.", 620, 430)),
  heading("10.3 The JSON API", 2),
  code([
    "$ curl http://localhost:3000/api/health",
    "{\"status\":\"ok\"}",
    "",
    "$ curl -c cookies.txt -X POST -H \"Content-Type: application/json\" \\",
    "    -d '{\"username\":\"omar\",\"password\":\"password123\"}' \\",
    "    http://localhost:3000/api/login",
    "{\"username\":\"omar\",\"status\":\"logged in\"}",
    "",
    "$ curl -b cookies.txt http://localhost:3000/api/whoami",
    "{\"username\":\"omar\"}",
  ]),
  spacer(),
  p([{ text: "One line per request appears in the terminal, from the framework's " }, monoRun("Logging"), { text: " filter: method, path, status, duration and response size." }]),
  code([
    "GET /login 200 14 ms - 918b",
    "POST /login 302 8 ms - 0b",
    "GET /feed 200 14 ms - 4.0kb",
  ]),
);

/* ------------------------------ 11 challenges ------------------------------ */
children.push(
  heading("11. Challenges and lessons learned", 1),
  bullet([{ text: "Reflection is where the ORM lives, and it bit back. ", bold: true }, { text: "Primitive fields cannot be null, so every read had to distinguish absent columns from default values; setAccessible is required everywhere; constructors are cached after the first reflective instantiation showed up as a cost." }]),
  bullet([{ text: "Writing a language taught us why errors are hard. ", bold: true }, { text: "Reporting all lex errors in one pass (instead of failing on the first) forced the lexer to recover and keep scanning, and every token now carries a line and column so the parser can point at the right character." }]),
  bullet([{ text: "Route ordering is a correctness issue, not a detail. ", bold: true }, { text: "/posts/new must beat /posts/:id; our first version matched in registration order and got this wrong. The specificity sort (penalizing wildcard-containing patterns) fixed the class of bug, not one instance." }]),
  bullet([{ text: "Cookies are harder than they look. ", bold: true }, { text: "HttpServer allows one Set-Cookie header, so Response merges values and Server fans them out on write; HEAD responses must return headers without a body." }]),
  bullet([{ text: "Scope discipline. ", bold: true }, { text: "The view language once aimed at compiling to Java classes; interpreting was simpler, safer and better at error reporting. Cutting that saved weeks and lost nothing the demo needs." }]),
  bullet([{ text: "Tests should have come first. ", bold: true }, { text: "We wrote the suite late, and it immediately caught behavior we had assumed rather than verified. The next project starts with the test skeleton." }]),
);

/* ------------------------------ 12 limitations ------------------------------ */
children.push(
  heading("12. Limitations and future work", 1),
  tbl(
    ["Limitation", "Why it exists", "How we would extend it"],
    [
      ["Sessions are in-memory", "A map with a TTL is enough for one instance", "Extract the store behind an interface; add a JDBC or file-backed implementation"],
      ["Template globals are scalars only", "The resolver's variable model is flat", "Typed globals carrying lists and objects, which completes .shava components (the demo's feed page currently builds its cards in Java)"],
      ["No joins in Query", "Whitelisted single-table queries kept the builder small", "Add join clauses behind the same sanitize-then-bind discipline"],
      ["Schema changes are manual DDL", "No migration framework in scope", "A versioned migration runner over Schema.createTableIfNotExists"],
      ["SQLite-friendly types only", "The demo targets SQLite", "Map more Java types per dialect; test against a second engine"],
    ],
    [2400, 3100, 3500],
  ),
);

/* ------------------------------ 13 contributions ------------------------------ */
children.push(
  heading("13. Team contributions", 1),
  p("Both of us reviewed and can explain every part; the split below is where the primary work happened."),
  tbl(
    ["Area", "Omar Afifi", "George Onsy"],
    [
      ["Web layer (Server, routing, filters, sessions, Request/Response)", "Primary", "Review, tests"],
      ["Data layer (Database, Query, Mapper, EntityMeta, Schema)", "Review, tests", "Primary"],
      ["View layer (lexer, parser, resolver, CLI)", "Primary", "Review"],
      ["SHAvaBook controllers, models and seeding", "Review", "Primary"],
      [".shava views and public/ frontend assets", "Both", "Both"],
      ["Test suite (45 tests)", "Routing and view tests", "Data layer tests"],
      ["Design decisions and API shape", "Both", "Both"],
      ["Documentation and this report", "Both", "Both"],
    ],
    [4400, 2300, 2300],
  ),
);

/* ------------------------------ 14 references ------------------------------ */
children.push(
  heading("14. References", 1),
  bullet("Oracle. com.sun.net.httpserver (JDK 21 documentation). docs.oracle.com."),
  bullet("Express.js documentation and API reference. expressjs.com."),
  bullet("Mongoose ODM documentation, the API shape our model layer follows. mongoosejs.com."),
  bullet("Gson, user guide and javadoc. github.com/google/gson."),
  bullet("sqlite-jdbc, xerial driver documentation. github.com/xerial/sqlite-jdbc."),
  bullet("JUnit 5 user guide. junit.org."),
  bullet("Maven documentation, multi-module builds and plugins. maven.apache.org."),
  bullet("GoF, Gamma, Helm, Johnson, Vlissides. Design Patterns: Elements of Reusable Object-Oriented Software."),
  bullet("Zahran, S. OOP with Java: Course Project Guidelines (Fall 2026)."),
  p([{ text: "Tools and AI assistance: ", bold: true }, { text: "[to be completed by the team in line with the course policy on disclosure]", italics: true, color: MUTED }]),
);

/* ------------------------------ appendix ------------------------------ */
children.push(
  heading("Appendix A. Building the deliverables", 1),
  bullet("Framework and demo: mvn install at the repository root, then ./run_demo.sh."),
  bullet("Tests: mvn test (45 tests)."),
  bullet("Docs site: pnpm install && pnpm run build inside docs-site/."),
  bullet("UML sources: docs/UML.md (Mermaid, rendered natively on GitHub); the PNG figures in this report are generated from those exact sources."),
  bullet("Presentation: presentation/SHAva_Presentation.pptx."),
);

  const doc = new Document({
    creator: "Omar Afifi and George Onsy",
    title: "SHAva: an Express.js-style web framework for Java. Technical Report",
    styles: {
      default: {
        document: { run: { font: FONT, size: 22, color: TEXT } },
      },
    },
    numbering: {
      config: [{
        reference: "bul",
        levels: [{
          level: 0,
          format: LevelFormat.BULLET,
          text: "\u2022",
          alignment: AlignmentType.LEFT,
          style: { paragraph: { indent: { left: 560, hanging: 280 } } },
        }],
      }],
    },
    sections: [{
      properties: {
        page: { margin: { top: 1440, bottom: 1440, left: 1440, right: 1440 } },
      },
      children,
    }],
  });

  const buf = await Packer.toBuffer(doc);
  fs.writeFileSync(OUT, buf);
  console.log("wrote", OUT, buf.length, "bytes");
}

main().catch(e => { console.error(e); process.exit(1); });
