import React from "react";

/* Small content helpers */

function Code({ children }) {
  return <pre className="code">{children}</pre>;
}

function Section({ id, title, kicker, children }) {
  return (
    <section id={id} className="section">
      {kicker && <p className="kicker">{kicker}</p>}
      <h2>{title}</h2>
      {children}
    </section>
  );
}

function Table({ rows }) {
  return (
    <table className="table">
      <tbody>
        {rows.map(([a, b], i) => (
          <tr key={i}>
            <td className="table-key">{a}</td>
            <td>{b}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/* Page */

const NAV = [
  ["getting-started", "Getting started"],
  ["model-layer", "Model layer (M)"],
  ["controllers", "Controllers (C)"],
  ["sessions-logging", "Sessions & logging"],
  ["views", "View layer (V, in development)"],
];

export default function App() {
  return (
    <div className="layout">
      <aside className="sidebar">
        <a className="brand" href="#top">
          <img src="/logo.jpeg" alt="SHAva" className="brand-logo" />
          <span>SHAva docs</span>
        </a>
        <nav>
          {NAV.map(([id, label]) => (
            <a key={id} href={`#${id}`}>{label}</a>
          ))}
        </nav>
        <p className="sidebar-note">version 0.1.0 · Apache-2.0</p>
      </aside>

      <main id="top">
        {/* Hero */}
        <header className="hero">
          <h1>SHAva</h1>
          <p className="tagline">
            An Express.js-style web framework for Java — annotation controllers, a
            Mongoose-like mini-ORM, built on the JDK's built-in HTTP server. JSON via Gson.
          </p>
          <div className="hero-actions">
            <a className="btn" href="#getting-started">Get started</a>
            <a className="btn ghost" href="https://github.com/Omar-Afifi-Salama/SHAva">GitHub</a>
          </div>
        </header>

        {/* Getting started */}
        <Section id="getting-started" kicker="five minutes" title="Getting started">
          <p>
            Add the framework to your <code>pom.xml</code> (it resolves from your local repo
            after <code>mvn install</code>; Central publishing is planned):
          </p>
          <Code>{`<dependency>
    <groupId>com.framework</groupId>
    <artifactId>shava</artifactId>
    <version>0.1.0</version>
</dependency>`}</Code>
          <p>Boot a server and register controllers:</p>
          <Code>{`Database db = new Database(new SQLiteDataSource()); // any javax.sql.DataSource
Model.use(db);

Server server = new Server(3000);
server.registerControllers(UserController.class);
server.start();`}</Code>
          <p>
            The repository ships a runnable demo (SHAvaBook: posts, comments, toggleable votes):
          </p>
          <Code>{`git clone https://github.com/Omar-Afifi-Salama/SHAva.git && cd SHAva
./run_demo.sh     # builds both modules, seeds data, serves on :3000`}</Code>
        </Section>

        {/* Model layer */}
        <Section id="model-layer" kicker="the M in MVC" title="Model layer">
          <p>
            A model is a plain Java class. <code>EntityMeta</code> scans it once and caches the
            table name, id and columns — every field maps to a snake_case column
            (<code>userId</code> → <code>user_id</code>).
          </p>
          <Code>{`@Table("users")
public class User extends Model<User> {
    @Id private int id;              // auto-increment by default; manual ids supported too
    @Required private String username;
    @Required private String password;
    public User() {}                 // used for hydration
}`}</Code>
          <p>ActiveRecord style: instances know how to persist themselves.</p>
          <Code>{`User user = new User();
user.setUsername("omar");
user.setPassword("secret");
user.save();                        // INSERT, generated id written back

user.setPassword("newer-secret");
user.save();                        // UPDATE ... WHERE id = ?

user.delete();
Optional<User> found = Model.find(User.class, 1);`}</Code>
          <p>
            The fluent query builder accumulates conditions and only hits the database on a
            terminal call. Column names are snake-cased and validated; values are always bound
            as <code>?</code> parameters, so injection is impossible by construction.
          </p>
          <Code>{`List<User> admins = Model.query(User.class)
    .where("username", "LIKE", "a%")
    .whereNotNull("password")
    .orderByDesc("id")
    .limit(10)
    .get();

boolean exists = Model.query(User.class).where("username", "omar").exists();`}</Code>
          <p>
            Two mapping directions, one shared metadata cache:
            <code>Mapper.row(resultSet, User.class)</code> hydrates rows;
            <code>Mapper.bind(User.class, formParams)</code> hydrates from request data,
            validating <code>@Required</code> fields and never touching <code>@Id</code>.
          </p>
          <p>When you need more than the ORM, drop to raw SQL with a row-mapper lambda:</p>
          <Code>{`List<VoteTally> rows = Model.db().query(
    "SELECT post_id, SUM(CASE WHEN value = 1 THEN 1 ELSE 0 END) "
        + "FROM votes WHERE post_id = ? GROUP BY post_id",
    rs -> new VoteTally(rs.getInt(1), rs.getInt(2)),
    postId);`}</Code>
          <p>
            Tables are built in Java — no migration files:
          </p>
          <Code>{`new Schema(db).createTableIfNotExists("users", t -> {
    t.id();
    t.string("username").notNull().unique();
    t.string("password").notNull();
});`}</Code>
          <Table rows={[
            ["@Table(\"name\")", "table name override (defaults to snake-cased class name)"],
            ["@Id", "primary key; autoIncrement = true by default, manual ids supported"],
            ["@Required", "Mapper.bind validation"],
          ]} />
        </Section>

        {/* Controllers */}
        <Section id="controllers" kicker="the C in MVC" title="Controllers">
          <p>
            Controllers are plain classes; routes are annotations, exactly like Express
            decorators. Every handler takes a <code>Request</code> and returns a
            <code> Response</code>.
          </p>
          <Code>{`@Controller("/posts")
@Use({ Logging.class, AuthFilter.class })   // filters wrap every route
public class PostController {

    @Get("/:id")
    public Response show(Request req) {
        return Response.json(Model.find(Post.class, Integer.parseInt(req.param("id"))).orElse(null));
    }

    @Post("/")
    public Response create(Request req) {
        Post post = Mapper.bind(Post.class, req.getBodyParams());
        post.save();
        return Response.redirect("/posts/" + post.getId());
    }

    @Delete("/:id")
    public Response destroy(Request req) {
        Model.query(Post.class).where("id", req.param("id")).delete();
        return Response.json(Map.of("status", "deleted"));
    }
}`}</Code>
          <Table rows={[
            ["@Controller(\"/base\")", "class-level base path"],
            ["@Get/@Post/@Put/@Delete/@Patch/@Options(\"path\")", "route annotations"],
            ["@Use({Filter.class})", "middleware at class or method level"],
            [":param in paths", "req.param(\"param\") — path → query → body lookup"],
          ]} />
          <p>Request, at a glance:</p>
          <Code>{`req.param("id")            // path param -> query param -> body param
req.getBodyParam("title")  // form-encoded bodies
req.jsonBody()             // parsed JSON body (Gson); also jsonBody(User.class)
req.getCookie("session")
req.getAttribute("key")    // filter -> controller state`}</Code>
          <p>Response, at a glance — one headers map, Content-Type included:</p>
          <Code>{`Response.html("<h1>hi</h1>")
Response.json(Map.of("status", "ok"))      // serialized by Gson, escaped
Response.redirect("/feed")
Response.error(404, "Not found")
Response.redirect("/feed").setCookie("session", token, "Path=/; HttpOnly")`}</Code>
          <p>
            Filters are the middleware: implement <code>Filter</code>, wrap the chain, or
            short-circuit. Built-in <code>Logging</code> prints Morgan-style lines —
            <code> GET /feed 200 4.13 ms - 1.2kb</code> — colored by method and status.
          </p>
          <Code>{`public class AuthFilter implements Filter {
    public Response doFilter(Request req, FilterChain chain) {
        if (Sessions.from(req).isPresent()) return chain.next(req);
        return Response.redirect("/login");   // short-circuit
    }
}`}</Code>
        </Section>

        {/* Sessions & logging */}
        <Section id="sessions-logging" kicker="built in" title="Sessions & logging">
          <p>
            Cookie sessions are framework-level: token → attribute map, 7-day expiry, swept
            automatically. No cookie parsing in user code.
          </p>
          <Code>{`Sessions.Session session = Sessions.start();
session.data().put("userId", user.getId());
return Response.redirect("/feed").setHeader("Set-Cookie", session.cookie());

Optional<Sessions.Session> current = Sessions.from(req);
Sessions.destroy(req);                      // logout
Response.redirect("/login").setHeader("Set-Cookie", Sessions.expiredCookie());`}</Code>
        </Section>

        {/* Views — in development */}
        <Section id="views" kicker="the V in MVC — in development" title="View layer">
          <p>
            The view layer is being rebuilt as a compiled template language: C-style logic with
            HTML as first-class syntax. This is the target syntax — brace-based elements, typed
            declarations, and <code>${"{expression}"}</code> interpolation.
          </p>
          <Code>{`int x = 5;
double y = 3.0;
bool z = true;
str a = 'abcdefg';

void fn greet(str name) {
    #h1(class: "title", id: "main") {
        #span(class: "highlight") { "Hello " ${"{name}"} }
    }
}

if (x.to_double() > y) {
    #p { "x wins" }
}

for (int i = 0; i < 5; i += 1) {
    #li(class: "item") { ${"{items[i].title}"} }
}

while (true) {
    break;
}`}</Code>
          <Table rows={[
            ["typed declarations", "int, double, bool, str"],
            ["functions", "void fn name(params) { ... }"],
            ["control flow", "if / while / for — C-style conditions and increments"],
            ["elements", "#tag(attr: value, ...) { children }"],
            ["interpolation", "${expression} inside element bodies"],
          ]} />
          <p className="soon">
            Status: under active development on the view-layer branch. The model and controller
            layers documented above are stable and usable today.
          </p>
        </Section>

        <footer className="footer">
          <p>SHAva · Apache-2.0 · built by Omar Afifi &amp; George Onsy</p>
        </footer>
      </main>
    </div>
  );
}
