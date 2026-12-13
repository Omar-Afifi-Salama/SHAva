// Builds presentation/SHAva_Presentation.pptx
// Colors come from the docs site dark theme (docs-site/src/styles.css).
const pptxgen = require("pptxgenjs");

const OUT = "/home/omar/Coding/SHAva/presentation/SHAva_Presentation.pptx";
const ASSETS = "/home/omar/Coding/SHAva/presentation/assets";
const BG = "/tmp/user/1000/opencode/deck-build/bg-dark.png";
const LOGO = "/home/omar/Coding/SHAva/docs/assets/SHAva_Logo.jpeg";

// site palette
const C = {
  bg: "0D1117",
  panel: "161B22",
  panelAlt: "10151C",
  border: "2A2F3A",
  text: "E6EDF3",
  muted: "9AA4B2",
  accent: "F5F467",
  violet: "A78BFA",
  green: "8FBE6D",
  red: "E5534B",
  blue: "6CB6FF",
};

const FONT = "Arial";
const MONO = "Courier New";
const PW = 13.33;
const PH = 7.5;
const MX = 0.62;

const pres = new pptxgen();
pres.layout = "LAYOUT_WIDE";
pres.author = "Omar Afifi and George Onsy";
pres.company = "SHAva";
pres.title = "SHAva: an Express.js-style web framework for Java";

let pageNum = 0;
let currentSection = null;

function slideBase(sectionTitle) {
  if (sectionTitle && sectionTitle !== currentSection) {
    pres.addSection({ title: sectionTitle });
    currentSection = sectionTitle;
  }
  pageNum += 1;
  const s = pres.addSlide({ sectionTitle });
  s.background = { path: BG };
  if (pageNum > 1) {
    s.addText(String(pageNum).padStart(2, "0"), {
      isTextBox: true,
      x: PW - 0.75,
      y: PH - 0.52,
      w: 0.5,
      h: 0.3,
      fontFace: FONT,
      fontSize: 10,
      color: C.muted,
      align: "right",
      margin: 0,
    });
  }
  return s;
}

function kicker(s, text) {
  s.addText(text.toUpperCase(), {
    isTextBox: true,
    x: MX,
    y: 0.42,
    w: 6,
    h: 0.3,
    fontFace: FONT,
    fontSize: 11,
    bold: true,
    color: C.accent,
    charSpacing: 3,
    margin: 0,
  });
}

function title(s, text, opts = {}) {
  s.addText(text, {
    isTextBox: true,
    x: MX,
    y: 0.68,
    w: opts.w || PW - MX * 2,
    h: 0.75,
    fontFace: FONT,
    fontSize: opts.size || 27,
    bold: true,
    color: C.text,
    margin: 0,
  });
}

function panel(s, x, y, w, h, fill = C.panel) {
  s.addShape("roundRect", {
    x,
    y,
    w,
    h,
    rectRadius: 0.09,
    fill: { color: fill },
    line: { color: C.border, width: 1 },
  });
}

// tiny java/.shava highlighter -> pptxgenjs runs
function highlight(line, lang) {
  const runs = [];
  if (lang === "term") {
    runs.push({ text: line, options: { color: line.trim().startsWith("$") ? C.text : C.green } });
    return runs;
  }
  const kw = lang === "shava"
    ? /^(#|yield|if|else|elif|for|while|fn|return|str|int|double|bool|true|false)$/
    : /^(public|private|protected|static|final|class|interface|abstract|extends|implements|return|new|void|int|long|boolean|double|var|if|else|for|while|this|super|record|sealed|permits|transient|try|catch|throws|throw)$/;
  const re = /(\/\/.*$)|("(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*')|(@\w+)|(\w+)|(\s+)|(.)/g;
  let m;
  while ((m = re.exec(line)) !== null) {
    const [tok, comment, str, ann, word, ws] = m;
    let color = C.text;
    if (comment) color = "6E7A8A";
    else if (str) color = C.green;
    else if (ann) color = C.accent;
    else if (word) {
      if (kw.test(word)) color = C.violet;
      else if (/^[A-Z]/.test(word)) color = C.blue;
    }
    runs.push({ text: tok, options: { color } });
  }
  if (runs.length === 0) runs.push({ text: " ", options: { color: C.text } });
  return runs;
}

function codeBlock(s, x, y, w, h, code, opts = {}) {
  panel(s, x, y, w, h, opts.fill || C.panelAlt);
  const lang = opts.lang || "java";
  const lines = code.split("\n");
  const runs = [];
  lines.forEach((ln, i) => {
    const hl = highlight(ln, lang);
    hl.forEach((r, j) => {
      const o = { ...r.options };
      if (i < lines.length - 1 && j === hl.length - 1) o.breakLine = true;
      runs.push({ text: r.text, options: o });
    });
  });
  s.addText(runs, {
    isTextBox: true,
    x: x + 0.22,
    y: y + 0.14,
    w: w - 0.44,
    h: h - 0.28,
    fontFace: MONO,
    fontSize: opts.size || 12,
    color: C.text,
    valign: "top",
    margin: 0,
    lineSpacingMultiple: 1.12,
  });
  if (opts.caption) {
    s.addText(opts.caption, {
      isTextBox: true,
      x: x + 0.22,
      y: y + h - 0.36,
      w: w - 0.44,
      h: 0.26,
      fontFace: MONO,
      fontSize: 10,
      color: C.muted,
      margin: 0,
    });
  }
}

function bullets(s, x, y, w, items, opts = {}) {
  const runs = [];
  items.forEach((it, i) => {
    const parts = Array.isArray(it) ? it : [{ text: it }];
    parts.forEach((p, j) => {
      const o = {
        fontFace: p.fontFace || FONT,
        fontSize: opts.size || 13,
        color: p.color || C.text,
        bold: p.bold || false,
      };
      const last = j === parts.length - 1;
      if (last) {
        o.bullet = { code: "2022", indent: 14 };
        if (i < items.length - 1) {
          o.breakLine = true;
          o.paraSpaceAfter = opts.gap || 10;
        }
      }
      runs.push({ text: p.text, options: o });
    });
  });
  s.addText(runs, {
    isTextBox: true,
    x,
    y,
    w,
    h: opts.h || 4.5,
    valign: "top",
    margin: 0,
    lineSpacingMultiple: 1.18,
  });
}

function card(s, x, y, w, h, head, body, opts = {}) {
  panel(s, x, y, w, h);
  s.addText(head, {
    isTextBox: true,
    x: x + 0.24,
    y: y + 0.18,
    w: w - 0.48,
    h: 0.34,
    fontFace: FONT,
    fontSize: opts.headSize || 15,
    bold: true,
    color: opts.headColor || C.accent,
    margin: 0,
  });
  s.addText(body, {
    isTextBox: true,
    x: x + 0.24,
    y: y + 0.56,
    w: w - 0.48,
    h: h - 0.72,
    fontFace: FONT,
    fontSize: opts.bodySize || 12.5,
    color: C.text,
    valign: "top",
    margin: 0,
    lineSpacingMultiple: 1.16,
  });
}

function arrow(s, x1, y, x2) {
  s.addShape("line", {
    x: x1,
    y: y,
    w: x2 - x1,
    h: 0,
    line: { color: C.muted, width: 1.75, endArrowType: "triangle" },
  });
}

/* ------------------------------------------------------------------ */
/* 1 · title                                                          */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase();
  s.addImage({ path: LOGO, x: 5.14, y: 1.05, w: 3.05, h: 1.71, rounding: true });
  s.addText("An Express.js-style web framework for Java", {
    isTextBox: true,
    x: 1.5,
    y: 3.0,
    w: PW - 3,
    h: 0.5,
    align: "center",
    fontFace: FONT,
    fontSize: 21,
    color: C.text,
    margin: 0,
  });
  s.addText("Annotation controllers  ·  Mongoose-like mini-ORM  ·  .shava template language", {
    isTextBox: true,
    x: 1.5,
    y: 3.58,
    w: PW - 3,
    h: 0.4,
    align: "center",
    fontFace: FONT,
    fontSize: 13,
    color: C.accent,
    margin: 0,
  });
  s.addText(
    [
      { text: "Omar Afifi", options: { bold: true, color: C.text } },
      { text: "     George Onsy", options: { bold: true, color: C.text } },
    ],
    {
      isTextBox: true,
      x: 1.5,
      y: 4.95,
      w: PW - 3,
      h: 0.35,
      align: "center",
      fontFace: FONT,
      fontSize: 15,
      margin: 0,
    }
  );
  s.addText("Object-Oriented Programming with Java  ·  Dr. Shady Zahran  ·  December 2026", {
    isTextBox: true,
    x: 1.5,
    y: 5.38,
    w: PW - 3,
    h: 0.35,
    align: "center",
    fontFace: FONT,
    fontSize: 12,
    color: C.muted,
    margin: 0,
  });
  s.addNotes(
    "Open with the one-liner: SHAva is an Express.js-style web framework for Java. " +
    "Say the plan: two minutes on why we built it, a walkthrough of the three layers, a live demo, then design decisions and testing. " +
    "Keep this slide under 45 seconds."
  );
})();

/* ------------------------------------------------------------------ */
/* 2 · the problem                                                    */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Problem");
  kicker(s, "The problem");
  title(s, "Java backends are glued together by hand");

  const rows = [
    ["Raw HTTP plumbing.", "Paths, form bodies, cookies and headers get parsed again in every project."],
    ["Hand-rolled SQL.", "Connection juggling, string-built queries and manual row mapping, per table."],
    ["Glue everywhere.", "Routing, validation, sessions and logging are rewritten each time, and each copy drifts."],
  ];
  let ry = 1.95;
  rows.forEach((r) => {
    s.addText(r[0], {
      isTextBox: true,
      x: MX,
      y: ry,
      w: 6.9,
      h: 0.32,
      fontFace: FONT,
      fontSize: 14.5,
      bold: true,
      color: C.text,
      margin: 0,
    });
    s.addText(r[1], {
      isTextBox: true,
      x: MX,
      y: ry + 0.36,
      w: 6.9,
      h: 0.62,
      fontFace: FONT,
      fontSize: 12.5,
      color: C.muted,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.18,
    });
    ry += 1.24;
  });

  panel(s, 7.9, 1.95, 4.8, 2.75);
  s.addText("What other stacks already know", {
    isTextBox: true,
    x: 8.14,
    y: 2.13,
    w: 4.3,
    h: 0.32,
    fontFace: FONT,
    fontSize: 14,
    bold: true,
    color: C.accent,
    margin: 0,
  });
  s.addText(
    "Express made Node routing readable at a glance. Mongoose made models feel like plain objects.\n\nJava has Spring, but for a course-sized app it brings a container, config and ceremony.",
    {
      isTextBox: true,
      x: 8.14,
      y: 2.53,
      w: 4.3,
      h: 2.0,
      fontFace: FONT,
      fontSize: 12.5,
      color: C.text,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.2,
    }
  );

  s.addText(
    [
      { text: "So the project became two things: ", options: { color: C.muted } },
      { text: "a small framework other code can build on, and a real app built on it.", options: { color: C.accent, bold: true } },
    ],
    {
      isTextBox: true,
      x: MX,
      y: 5.85,
      w: PW - MX * 2,
      h: 0.7,
      fontFace: FONT,
      fontSize: 15,
      margin: 0,
    }
  );
  s.addNotes(
    "Frame the problem from experience: every mini-project we wrote before started with the same 200 lines of boilerplate. " +
    "Point out that the pitch is not 'we built a social network', it is 'we built the layer under one'. " +
    "The right panel pre-empts the obvious question: why not just use Spring? Answer: the point is learning what a framework actually is."
  );
})();

/* ------------------------------------------------------------------ */
/* 3 · what SHAva is                                                  */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Framework");
  kicker(s, "The framework");
  title(s, "Three layers, one small library");

  const layers = [
    {
      tag: "C",
      name: "Web layer",
      body: "Annotation controllers, middleware filters and sessions, served by the JDK's built-in HTTP server.",
      classes: "Server · RouteRegistry · FilterChain · Sessions · Request · Response",
    },
    {
      tag: "M",
      name: "Model layer",
      body: "A Mongoose-like mini-ORM over JDBC. Annotate a class and get persistence, queries and validation.",
      classes: "Model<T> · Database · Query<T> · Mapper · EntityMeta · Schema",
    },
    {
      tag: "V",
      name: "View layer",
      body: "The .shava template language: its own lexer, parser and interpreter that render escaped HTML.",
      classes: "Transpiler · CLexer · Parser · AST · Resolver",
    },
  ];
  const w = 3.93,
    gap = 0.24,
    y = 1.85;
  layers.forEach((l, i) => {
    const x = MX + i * (w + gap);
    panel(s, x, y, w, 3.35);
    s.addShape("ellipse", {
      x: x + 0.24,
      y: y + 0.24,
      w: 0.52,
      h: 0.52,
      fill: { color: C.accent },
      line: { type: "none" },
    });
    s.addText(l.tag, {
      isTextBox: true,
      x: x + 0.24,
      y: y + 0.24,
      w: 0.52,
      h: 0.52,
      align: "center",
      valign: "middle",
      fontFace: FONT,
      fontSize: 18,
      bold: true,
      color: C.bg,
      margin: 0,
    });
    s.addText(l.name, {
      isTextBox: true,
      x: x + 0.94,
      y: y + 0.3,
      w: w - 1.2,
      h: 0.4,
      fontFace: FONT,
      fontSize: 16,
      bold: true,
      color: C.text,
      valign: "middle",
      margin: 0,
    });
    s.addText(l.body, {
      isTextBox: true,
      x: x + 0.24,
      y: y + 1.0,
      w: w - 0.48,
      h: 1.35,
      fontFace: FONT,
      fontSize: 12.5,
      color: C.text,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.18,
    });
    s.addText(l.classes, {
      isTextBox: true,
      x: x + 0.24,
      y: y + 2.5,
      w: w - 0.48,
      h: 0.7,
      fontFace: MONO,
      fontSize: 10,
      color: C.muted,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.25,
    });
  });

  const stats = [
    ["1", "runtime dependency (Gson)"],
    ["0", "HTTP dependencies: the JDK itself"],
    ["3,700", "lines of framework code"],
    ["Java 21", "virtual threads and records"],
  ];
  const sw = 2.92;
  stats.forEach((st, i) => {
    const x = MX + i * (sw + 0.2);
    panel(s, x, 5.6, sw, 1.15);
    s.addText(st[0], {
      isTextBox: true,
      x: x + 0.2,
      y: 5.72,
      w: sw - 0.4,
      h: 0.45,
      fontFace: FONT,
      fontSize: 21,
      bold: true,
      color: C.accent,
      margin: 0,
    });
    s.addText(st[1], {
      isTextBox: true,
      x: x + 0.2,
      y: 6.22,
      w: sw - 0.4,
      h: 0.4,
      fontFace: FONT,
      fontSize: 11,
      color: C.muted,
      margin: 0,
    });
  });
  s.addNotes(
    "Walk left to right: request handling, persistence, rendering. Stress the constraint we set: the framework itself depends only on Gson. " +
    "Everything else, including the HTTP server, is already in the JDK. The stat strip is the 'small library' claim made concrete."
  );
})();

/* ------------------------------------------------------------------ */
/* 4 · code sample                                                    */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Framework");
  kicker(s, "Developer experience");
  title(s, "A model and a controller, end to end");

  codeBlock(
    s,
    MX,
    1.85,
    7.55,
    4.9,
    `@Table("users")
public class User extends Model<User> {
    @Id private int id;
    @Required private String username;
    @Required private String password;
    public User() {}
}

@Controller("/users")
public class UserController {

    @Post("/")
    public Response create(Request req) {
        User user = Mapper.bind(User.class, req.getBodyParams());
        user.save();
        return Response.redirect("/users/" + user.getId());
    }
}`,
    { size: 12, caption: "the whole handler: binding, validation, persistence, redirect" }
  );

  const notes = [
    "@Required is checked when form data is bound; a missing field throws before any SQL runs.",
    "save() decides insert vs update and writes the id back into the object.",
    "Response has factories for json, html, redirect, error and shava.",
    "req.param() looks in path params, then query string, then body.",
  ];
  bullets(s, 8.5, 1.95, 4.25, notes, { size: 12.5, gap: 13, h: 4.6 });
  s.addNotes(
    "This is the slide to slow down on. Read the code aloud once: annotate a class, annotate a method, bind, save, redirect. " +
    "Compare with what the same handler looks like written against raw servlets or HttpExchange. " +
    "If asked: the GET side is the same pattern with Model.find returning Optional."
  );
})();

/* ------------------------------------------------------------------ */
/* 5 · request lifecycle                                              */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Architecture");
  kicker(s, "Architecture");
  title(s, "What happens on one request");

  const boxes = [
    { head: "Server", body: "Fair semaphore, 503 when full. Parses path, cookies, form body; 413 past 10 MiB." },
    { head: "RouteRegistry", body: "Routes compiled to regexes, sorted by specificity. 405 with Allow, static files, 404." },
    { head: "FilterChain", body: "Filters run in order, then the controller via reflection. Exceptions go to the error handler." },
    { head: "Response", body: "Status, headers, cookies fanned out. HEAD replies headers only." },
  ];
  const bw = 2.86,
    gap = 0.36,
    y = 2.1,
    bh = 2.55;
  boxes.forEach((b, i) => {
    const x = MX + i * (bw + gap);
    panel(s, x, y, bw, bh);
    s.addText(b.head, {
      isTextBox: true,
      x: x + 0.2,
      y: y + 0.2,
      w: bw - 0.4,
      h: 0.4,
      fontFace: MONO,
      fontSize: 14.5,
      bold: true,
      color: C.accent,
      margin: 0,
    });
    s.addText(b.body, {
      isTextBox: true,
      x: x + 0.2,
      y: y + 0.68,
      w: bw - 0.4,
      h: bh - 0.9,
      fontFace: FONT,
      fontSize: 11.5,
      color: C.text,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.18,
    });
    if (i < boxes.length - 1) arrow(s, x + bw + 0.03, y + bh / 2, x + bw + gap - 0.03);
  });

  s.addText(
    [
      { text: "Controllers get one ", options: { color: C.text } },
      { text: "Request", options: { color: C.accent, fontFace: MONO, bold: true } },
      { text: " and return one ", options: { color: C.text } },
      { text: "Response", options: { color: C.accent, fontFace: MONO, bold: true } },
      { text: ". A throwing controller never crashes the server.", options: { color: C.text } },
    ],
    {
      isTextBox: true,
      x: MX,
      y: 5.25,
      w: PW - MX * 2,
      h: 0.4,
      fontFace: FONT,
      fontSize: 13,
      margin: 0,
    }
  );

  codeBlock(
    s,
    MX,
    5.85,
    PW - MX * 2,
    1.0,
    `GET /feed 200 14 ms - 4.0kb     POST /login 302 8 ms - 0b     GET /feed 302 1 ms - 0b`,
    { lang: "term", size: 12, caption: "the Logging filter: colored, Morgan-style, attached with @Use(Logging.class)" }
  );
  s.addNotes(
    "Trace one real request from the demo: an unauthenticated GET /feed becomes a 302 to /login, and the log line proves it. " +
    "Mention the semaphore is fair, so under load nobody starves. The error handler is configured once on the server and wraps every controller."
  );
})();

/* ------------------------------------------------------------------ */
/* 6 · controllers and routing                                        */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Layer C");
  kicker(s, "Layer C · web");
  title(s, "Routes are discovered, sorted and guarded");

  panel(s, MX, 1.85, 5.6, 4.9);
  s.addText("The annotation surface", {
    isTextBox: true,
    x: MX + 0.24,
    y: 2.05,
    w: 5.1,
    h: 0.32,
    fontFace: FONT,
    fontSize: 14,
    bold: true,
    color: C.accent,
    margin: 0,
  });
  codeBlock(
    s,
    MX + 0.24,
    2.5,
    5.12,
    2.15,
    `@Controller("/posts")
@Use({ Logging.class, AuthFilter.class })
public class PostController {

    @Post("/:id/comments")
    public Response comment(Request req) { ... }
}`,
    { size: 11.5, fill: C.panelAlt }
  );
  bullets(
    s,
    MX + 0.24,
    4.85,
    5.1,
    [
      [{ text: "Eight annotations: Controller, Get, Post, Put, Patch, Delete, Options, Use.", options: { color: C.text } }],
      [{ text: "Handlers take one Request. Bad signatures throw at startup, not at request 500.", options: { color: C.text } }],
    ],
    { size: 11.5, gap: 8, h: 1.8 }
  );

  panel(s, 6.5, 1.85, 6.2, 4.9);
  s.addText("Rules the registry enforces", {
    isTextBox: true,
    x: 6.74,
    y: 2.05,
    w: 5.7,
    h: 0.32,
    fontFace: FONT,
    fontSize: 14,
    bold: true,
    color: C.accent,
    margin: 0,
  });
  bullets(
    s,
    6.74,
    2.55,
    5.7,
    [
      [{ text: "Path params like :id become regex capture groups; values land in req.param().", options: { color: C.text } }],
      [{ text: "Routes are sorted by specificity: static segments beat parameters.", options: { color: C.text } }],
      [{ text: "Wrong method on a matched path answers 405 with an Allow header.", options: { color: C.text } }],
      [{ text: "Unmatched GETs fall through to public/ static files, then the 404 handler.", options: { color: C.text } }],
      [{ text: "Sessions are HttpOnly cookies, valid 7 days, swept when stale.", options: { color: C.text } }],
    ],
    { size: 12.5, gap: 11, h: 4.0 }
  );
  s.addNotes(
    "Emphasize fail-fast: the registry validates controller signatures and rejects duplicate route patterns while the app is starting. " +
    "The specificity sort is the detail interviewers like: /posts/new must match before /posts/:id, and ours does because sorting penalizes wildcards."
  );
})();

/* ------------------------------------------------------------------ */
/* 7 · the mini-ORM                                                   */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Layer M");
  kicker(s, "Layer M · data");
  title(s, "Annotate a class, get a database");

  codeBlock(
    s,
    MX,
    1.85,
    6.6,
    3.15,
    `Post post = Model.query(Post.class)
    .where("author", "omar")
    .orderByDesc("createdAt")
    .limit(5)
    .get();

post.save();               // insert or update
post.delete();

Optional<Post> found = Model.find(Post.class, 3);`,
    { size: 12.5 }
  );

  bullets(
    s,
    MX,
    5.35,
    6.6,
    [
      [
        { text: "Raw SQL stays one call away with db.query(sql, mapper, params).", options: { color: C.text } },
      ],
    ],
    { size: 12.5, h: 0.9 }
  );

  panel(s, 7.5, 1.85, 5.2, 4.9);
  s.addText("Under the hood", {
    isTextBox: true,
    x: 7.74,
    y: 2.05,
    w: 4.7,
    h: 0.32,
    fontFace: FONT,
    fontSize: 14,
    bold: true,
    color: C.accent,
    margin: 0,
  });
  bullets(
    s,
    7.74,
    2.55,
    4.7,
    [
      [{ text: "EntityMeta reads @Table, @Id and fields once per class, cached.", options: { color: C.text } }],
      [{ text: "Query whitelists operators, sanitizes identifiers; values bound as ?", options: { color: C.text } }],
      [{ text: "Mapper.bind validates @Required and coerces form strings into typed fields.", options: { color: C.text } }],
      [{ text: "Works over any DataSource; the demo runs SQLite.", options: { color: C.text } }],
      [{ text: "SaveHook fires beforeSave and afterSave around every write.", options: { color: C.text } }],
    ],
    { size: 12.5, gap: 11, h: 4.1 }
  );
  s.addNotes(
    "The design bet: reflection metadata is parsed once and cached, so runtime cost is a map lookup. " +
    "SQL-injection defenses are two-layered: identifiers pass a whitelist regex and become snake_case, values are never interpolated, only bound. " +
    "If asked about joins: not yet, raw SQL covers it; that is a deliberate scope cut."
  );
})();

/* ------------------------------------------------------------------ */
/* 8 · the .shava view language                                       */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Layer V");
  kicker(s, "Layer V · views");
  title(s, "A template language with its own compiler pipeline");

  const stages = [".shava source", "CLexer", "Parser → AST", "Resolver", "HTML"];
  const sw = 2.2,
    gap = 0.28,
    y = 1.95,
    sh = 0.62;
  stages.forEach((st, i) => {
    const x = MX + i * (sw + gap);
    panel(s, x, y, sw, sh);
    s.addText(st, {
      isTextBox: true,
      x: x,
      y: y,
      w: sw,
      h: sh,
      align: "center",
      valign: "middle",
      fontFace: MONO,
      fontSize: 12,
      bold: i === 0 || i === stages.length - 1,
      color: i === 0 || i === stages.length - 1 ? C.accent : C.text,
      margin: 0,
    });
    if (i < stages.length - 1) arrow(s, x + sw + 0.02, y + sh / 2, x + sw + gap - 0.02);
  });

  codeBlock(
    s,
    MX,
    3.0,
    6.1,
    3.3,
    `#div(class: 'card') {
    #h2() { yield 'Hello, ' + name; }
    if (admin) {
        #a(href: '/admin') { yield 'Dashboard'; }
    }
    #hr();
}`,
    { size: 12.5, lang: "shava", caption: "the same language the welcome and login pages render with" }
  );

  codeBlock(
    s,
    7.0,
    3.0,
    5.7,
    2.4,
    `<div class="card">
  <h2>Hello, omar</h2>
  <a href="/admin">Dashboard</a>
  <hr>
</div>`,
    { size: 12.5, lang: "html", caption: "rendered, with every value HTML-escaped" }
  );

  s.addText(
    [
      { text: "Response.shava(view, globals) ", options: { fontFace: MONO, color: C.accent } },
      { text: "renders per request. The CLI (", options: { color: C.text } },
      { text: "java Main file.shava", options: { fontFace: MONO, color: C.accent } },
      { text: ") builds static sites to out/.", options: { color: C.text } },
    ],
    {
      isTextBox: true,
      x: 7.0,
      y: 5.7,
      w: 5.7,
      h: 1.0,
      fontFace: FONT,
      fontSize: 12,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.2,
    }
  );
  s.addNotes(
    "This is our most original component: a language with a lexer, parser and tree-walking interpreter, written from scratch. " +
    "Design choices worth defending: every lex error is collected in one pass and reported with line and column, and all output is escaped unless asked otherwise. " +
    "The interpreter is the GoF Interpreter pattern in its textbook form."
  );
})();

/* ------------------------------------------------------------------ */
/* 9 · demo                                                           */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Demo");
  kicker(s, "Demo");
  title(s, "SHAvaBook: the framework running a real app");

  panel(s, MX, 1.8, 7.4, 4.55);
  s.addImage({ path: ASSETS + "/05-feed-hero.png", x: MX + 0.1, y: 1.9, w: 7.2, h: 4.35 });

  bullets(
    s,
    8.35,
    1.95,
    4.35,
    [
      [{ text: "Seeded logins, posts, comments and votes, stored in SQLite.", options: { color: C.text } }],
      [{ text: "AuthFilter guards /feed and /posts; sessions via cookie.", options: { color: C.text } }],
      [{ text: "JSON API: /api/login, /api/whoami, /api/health.", options: { color: C.text } }],
      [{ text: "Every page: controllers + models + .shava templates.", options: { color: C.text } }],
    ],
    { size: 13, gap: 12, h: 3.2 }
  );
  s.addText(
    [{ text: "Live demo next. ", options: { bold: true, color: C.accent } }, { text: "Backup: the screenshots in this deck.", options: { color: C.muted } }],
    { isTextBox: true, x: 8.35, y: 5.6, w: 4.35, h: 0.6, fontFace: FONT, fontSize: 12, margin: 0 }
  );
  s.addNotes(
    "Switch to the live demo here: ./run_demo.sh, log in as oar, post, comment, vote, delete, then GET /api/whoami to show the session API. " +
    "Keep it under four minutes. If anything fails, the screenshot on this slide is the fallback."
  );
})();

/* ------------------------------------------------------------------ */
/* 10 · OOP pillars                                                   */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("OOP");
  kicker(s, "Course concepts");
  title(s, "Every required concept has a real job here");

  const items = [
    ["Inheritance", "Model<T extends Model<T>> gives save and delete to every entity; abstract Lexer becomes CLexer."],
    ["Polymorphism", "FilterChain dispatches any Filter; instanceof SaveHook fires hooks; sealed switch over the AST."],
    ["Abstraction", "Interfaces Filter, RowMapper<T>, SaveHook; the template AST is sealed."],
    ["Composition", "Server has a RouteRegistry has Routes has Filters; Database wraps any DataSource."],
    ["Encapsulation", "Private fields and private constructors; records are immutable value objects."],
    ["Exceptions", "DatabaseException, BindException and Signal each name a distinct failure."],
    ["Collections + generics", "Query<T>, RowMapper<T>, ConcurrentHashMap caches, Map.of constant tables."],
    ["Modern Java", "Records, sealed interfaces, pattern switch, text blocks, virtual threads."],
  ];
  const w = 6.0,
    h = 1.06,
    gx = 0.25,
    gy = 0.16;
  items.forEach((it, i) => {
    const col = i % 2,
      row = Math.floor(i / 2);
    const x = MX + col * (w + gx),
      y = 1.8 + row * (h + gy);
    panel(s, x, y, w, h, C.panel);
    s.addText(it[0], {
      isTextBox: true,
      x: x + 0.2,
      y: y + 0.13,
      w: 1.95,
      h: h - 0.26,
      fontFace: FONT,
      fontSize: 12.5,
      bold: true,
      color: C.accent,
      valign: "middle",
      margin: 0,
    });
    s.addText(it[1], {
      isTextBox: true,
      x: x + 2.2,
      y: y + 0.11,
      w: w - 2.4,
      h: h - 0.22,
      fontFace: FONT,
      fontSize: 10.5,
      color: C.text,
      valign: "middle",
      margin: 0,
      lineSpacingMultiple: 1.12,
    });
  });
  s.addNotes(
    "Do not read all eight. Pick three to say out loud: the CRTP on Model so save() returns the concrete type, the sealed AST so the switch over expressions is exhaustive, and the hook dispatch with pattern matching. " +
    "Every claim here points at a class the examiner can open."
  );
})();

/* ------------------------------------------------------------------ */
/* 11 · patterns                                                      */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Patterns");
  kicker(s, "Design patterns");
  title(s, "Patterns where they earn their place");

  const items = [
    ["MVC", "Data, web and view packages; the demo app sits on all three."],
    ["Chain of Responsibility", "Filter plus FilterChain; Logging and AuthFilter plug in and the server never names them."],
    ["Registry", "RouteRegistry owns routes; EntityMeta.CACHE and Sessions.STORE cache per key."],
    ["Builder", "TableBuilder and Query<T> chain into SQL; Column is an immutable record."],
    ["Strategy", "RowMapper<T> lambdas map rows ad hoc, like the demo's vote tally."],
    ["Interpreter", "Resolver walks the .shava AST and renders HTML, straight from the textbook."],
  ];
  const w = 3.93,
    h = 1.62,
    gap = 0.24;
  items.forEach((it, i) => {
    const col = i % 3,
      row = Math.floor(i / 3);
    const x = MX + col * (w + gap),
      y = 1.85 + row * (h + 0.22);
    panel(s, x, y, w, h);
    s.addText(it[0], {
      isTextBox: true,
      x: x + 0.22,
      y: y + 0.16,
      w: w - 0.44,
      h: 0.34,
      fontFace: FONT,
      fontSize: 14,
      bold: true,
      color: C.accent,
      margin: 0,
    });
    s.addText(it[1], {
      isTextBox: true,
      x: x + 0.22,
      y: y + 0.56,
      w: w - 0.44,
      h: h - 0.72,
      fontFace: FONT,
      fontSize: 11.5,
      color: C.text,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.16,
    });
  });
  s.addText(
    "Each pattern answers a problem we hit: middleware needed a chain, metadata a cache, SQL safe assembly.",
    {
      isTextBox: true,
      x: MX,
      y: 5.75,
      w: PW - MX * 2,
      h: 0.6,
      fontFace: FONT,
      fontSize: 12.5,
      color: C.muted,
      margin: 0,
    }
  );
  s.addNotes(
    "Same advice as the previous slide: pick two. The chain is the best story: the server calls chain.next() and knows nothing about logging or auth. " +
    "If asked which pattern we dropped: we considered Observer for session expiry and decided a TTL sweep was simpler."
  );
})();

/* ------------------------------------------------------------------ */
/* 12 · tradeoffs                                                     */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Decisions");
  kicker(s, "Decisions");
  title(s, "What we chose, and what we said no to");

  const rows = [
    {
      chose: "The JDK's built-in HTTP server",
      over: "Netty, Tomcat or Spring Boot",
      why: "Zero dependencies, and we own the whole request path.",
    },
    {
      chose: "A reflection-based ORM",
      over: "Annotation processing or codegen",
      why: "No build step. Parsing cost is paid once per class and cached.",
    },
    {
      chose: "Interpreting templates at runtime",
      over: "Compiling .shava to Java classes",
      why: "Errors report line and column in one pass; the CLI still builds static sites.",
    },
    {
      chose: "Failing fast at startup",
      over: "Permissive runtime config",
      why: "Duplicate routes, missing @Id and bad signatures throw before the first request.",
    },
  ];
  let y = 1.9;
  rows.forEach((r) => {
    panel(s, MX, y, PW - MX * 2, 1.14);
    s.addText(r.chose, {
      isTextBox: true,
      x: MX + 0.24,
      y: y + 0.14,
      w: 3.9,
      h: 0.86,
      fontFace: FONT,
      fontSize: 13,
      bold: true,
      color: C.accent,
      valign: "middle",
      margin: 0,
      lineSpacingMultiple: 1.1,
    });
    s.addText(
      [
        { text: "over ", options: { color: C.muted } },
        { text: r.over, options: { color: C.muted, italic: true } },
      ],
      {
        isTextBox: true,
        x: MX + 4.3,
        y: y + 0.14,
        w: 3.3,
        h: 0.86,
        fontFace: FONT,
        fontSize: 11.5,
        valign: "middle",
        margin: 0,
        lineSpacingMultiple: 1.12,
      }
    );
    s.addText(r.why, {
      isTextBox: true,
      x: MX + 7.9,
      y: y + 0.14,
      w: 4.15,
      h: 0.86,
      fontFace: FONT,
      fontSize: 11.5,
      color: C.text,
      valign: "middle",
      margin: 0,
      lineSpacingMultiple: 1.14,
    });
    y += 1.28;
  });
  s.addNotes(
    "Frame these as engineering decisions with rejected alternatives, which is exactly what the report's patterns section asks for. " +
    "The honest cost of reflection: slightly slower first touch per class and no compile-time checking. We accept both because the target is course-sized apps."
  );
})();

/* ------------------------------------------------------------------ */
/* 13 · testing                                                       */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Testing");
  kicker(s, "Testing");
  title(s, "45 tests behind mvn test");

  panel(s, MX, 1.85, 6.5, 3.55);
  s.addText("What the suite covers", {
    isTextBox: true,
    x: MX + 0.24,
    y: 2.05,
    w: 6.0,
    h: 0.32,
    fontFace: FONT,
    fontSize: 14,
    bold: true,
    color: C.accent,
    margin: 0,
  });
  bullets(
    s,
    MX + 0.24,
    2.55,
    6.0,
    [
      [{ text: "Mapper.bind: @Required, type coercion, bad formats.", options: { color: C.text } }],
      [{ text: "Query: filters, ordering, whereIn, delete, operator and identifier guards.", options: { color: C.text } }],
      [{ text: "Database on SQLite: insert, update, delete, SaveHook firing.", options: { color: C.text } }],
      [{ text: "EntityMeta and Schema: annotation parsing, DDL, invalid names.", options: { color: C.text } }],
      [{ text: "Routing: path matching, HEAD handling, path-param extraction.", options: { color: C.text } }],
      [{ text: "Transpiler: rendering, escaping, branch selection, void tags.", options: { color: C.text } }],
    ],
    { size: 12.5, gap: 10, h: 4.0 }
  );

  codeBlock(
    s,
    7.4,
    1.85,
    5.3,
    1.5,
    `$ mvn test
[INFO] Tests run: 45, Failures: 0, Errors: 0, Skipped: 0`,
    { lang: "term", size: 12.5 }
  );
  panel(s, 7.4, 3.6, 5.3, 2.8);
  s.addText(
    [
      { text: "Beyond the suite, the code fails fast by design. ", options: { bold: true, color: C.text } },
      {
        text: "Unsafe identifiers, unsupported operators and duplicate routes throw early. The error handler keeps a throwing controller from taking the server down.",
        options: { color: C.muted },
      },
    ],
    {
      isTextBox: true,
      x: 7.64,
      y: 3.8,
      w: 4.8,
      h: 2.4,
      fontFace: FONT,
      fontSize: 12.5,
      valign: "top",
      margin: 0,
      lineSpacingMultiple: 1.22,
    }
  );
  s.addNotes(
    "Be direct that the tests came late in the project and that this is a lesson we will name on the next slide. " +
    "If asked why only 45: they target the risky core, mapping, SQL assembly and template rendering, where bugs are silent, not the getters."
  );
})();

/* ------------------------------------------------------------------ */
/* 14 · close                                                         */
/* ------------------------------------------------------------------ */
(() => {
  const s = slideBase("Wrap-up");
  kicker(s, "Wrap-up");
  title(s, "Honest limits, and what comes next");

  const cols = [
    {
      head: "Known limits",
      body: "Sessions are in-memory, one instance only. Template globals are scalars. Schema changes are hand-run DDL, no migrations yet.",
    },
    {
      head: "Next steps",
      body: "Object-valued template globals to finish .shava components. A persistent session store. Joins in Query.",
    },
    {
      head: "Lessons",
      body: "Building a framework explains why big frameworks are big. One clean abstraction, the Filter, beat a dozen special cases. Tests first, next time.",
    },
  ];
  const w = 3.93,
    gap = 0.24;
  cols.forEach((cItem, i) => {
    const x = MX + i * (w + gap);
    card(s, x, 1.85, w, 2.35, cItem.head, cItem.body, { bodySize: 12.5, headColor: C.accent });
  });

  s.addShape("line", { x: MX, y: 4.6, w: PW - MX * 2, h: 0, line: { color: C.border, width: 1 } });

  s.addText("Thank you. Questions welcome.", {
    isTextBox: true,
    x: MX,
    y: 5.15,
    w: 6.5,
    h: 0.5,
    fontFace: FONT,
    fontSize: 20,
    bold: true,
    color: C.text,
    margin: 0,
  });
  s.addText(
    [
      { text: "github.com/Omar-Afifi-Salama/SHAva", options: { color: C.accent, fontFace: MONO } },
      { text: "   ·   Apache 2.0   ·   run_demo.sh starts everything", options: { color: C.muted } },
    ],
    {
      isTextBox: true,
      x: MX,
      y: 5.78,
      w: 9.5,
      h: 0.4,
      fontFace: FONT,
      fontSize: 12,
      margin: 0,
    }
  );
  s.addNotes(
    "Close on the lessons, not the feature list: the examiners grade understanding. " +
    "Invite the 'change it live' style questions and remind them both of us can answer for any class in the framework."
  );
})();

pres.writeFile({ fileName: OUT }).then(() => console.log("wrote", OUT));
