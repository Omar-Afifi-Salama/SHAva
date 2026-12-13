// Renders mermaid diagrams to PNG for the technical report.
// Class diagrams are extracted verbatim from docs/UML.md so they always match the code.
const { chromium } = require("playwright");
const fs = require("fs");
const path = require("path");

const OUT = "/home/omar/Coding/SHAva/presentation/assets/report";
fs.mkdirSync(OUT, { recursive: true });

// diagrams pulled from docs/UML.md
const uml = fs.readFileSync("/home/omar/Coding/SHAva/docs/UML.md", "utf8");
function blockAfter(header) {
  const idx = uml.indexOf(header);
  const start = uml.indexOf("```mermaid", idx) + "```mermaid".length;
  const end = uml.indexOf("```", start);
  return uml.slice(start, end).trim();
}
const classM = blockAfter("## M — the model layer");
const classC = blockAfter("## C — the controller/web layer");
const classV = blockAfter("## V — the view layer");

const diagrams = {
  "usecase": `
flowchart LR
    visitor(["Visitor"])
    member(["Logged-in member"])
    dev(["Developer using SHAva"])

    subgraph system["SHAvaBook, running on the SHAva framework"]
        uc1([Browse the welcome page])
        uc2([Create an account])
        uc3([Log in and log out])
        uc4([Read the feed])
        uc5([Publish a post])
        uc6([Comment on a post])
        uc7([Vote a post up or down])
        uc8([Delete an own post])
        uc9([Serve a .shava template])
        uc10([Bind form data to a model])
        uc11([Persist an entity])
    end

    visitor --> uc1
    visitor --> uc2
    visitor --> uc3
    member --> uc4
    member --> uc5
    member --> uc6
    member --> uc7
    member --> uc8
    uc2 -.->|"requires validation"| uc10
    uc3 -.->|"uses sessions"| uc9
    dev --> uc9
    dev --> uc10
    dev --> uc11
    uc5 -.-> uc11
    uc6 -.-> uc11
    uc7 -.-> uc11
`,

  "sequence-login": `
sequenceDiagram
    autonumber
    actor B as Browser
    participant AC as AuthController
    participant S as Sessions
    participant F as FilterChain
    participant R as RouteRegistry

    B->>R: GET /login
    R->>F: chain.next(request)
    F->>AC: login(request)
    AC-->>B: Response.shava("login.shava", globals)
    B->>R: POST /login (username, password)
    R->>F: chain.next(request)
    F->>AC: login(request)
    AC->>AC: Model.query(User.class).where("username", u).first()
    alt user found and password matches
        AC->>S: start()
        S-->>AC: Session(token, data)
        AC->>S: session.data().put("userId", id)
        AC-->>B: session.attach(Response.redirect("/feed"))
        Note over B,S: HttpOnly cookie stores the session token
    else wrong credentials
        AC-->>B: redirect("/login?error=1")
    end
`,

  "sequence-save": `
sequenceDiagram
    autonumber
    participant C as UserController
    participant M as Mapper
    participant EM as EntityMeta
    participant D as Database
    participant DB as SQLite (JDBC)

    C->>M: bind(User.class, formParams)
    M->>EM: of(User.class)
    EM-->>M: cached metadata
    M->>M: @Required present and value blank?
    alt required field missing
        M-->>C: throw BindException
    end
    M->>M: coerce("21", int.class)
    M-->>C: User instance
    C->>D: save(user)
    D->>EM: of(User.class)
    D->>EM: getIdValue(user)
    alt id is 0 (auto increment)
        D->>DB: INSERT INTO user (...) VALUES (...)
        DB-->>D: generated key
        D->>EM: setIdValue(user, key)
    else id already set
        D->>DB: UPDATE user SET ... WHERE id = ?
    end
    D-->>C: user
`,

  "state-session": `
stateDiagram-v2
    direction LR
    [*] --> Active: Sessions.start() sets a UUID cookie
    Active --> Active: request carries the cookie, data read or written
    Active --> Expired: 7 days pass, from() refuses stale entries
    Active --> Destroyed: Sessions.destroy(request) on logout
    Expired --> [*]: cookie cleared with Max-Age=0
    Destroyed --> [*]: sweep() prunes the store
`,

  "activity-request": `
flowchart TD
    A([HttpExchange arrives]) --> B{Semaphore permit free?}
    B -->|no| S503([503 Server too busy])
    B -->|yes| C[Parse path, method, headers, cookies, body]
    C --> D{Body larger than 10 MiB?}
    D -->|yes| S413([413 Payload too large])
    D -->|no| E{Route matches path?}
    E -->|no, GET| F{File exists under public/?}
    F -->|yes| G([Static file response])
    F -->|no| H([404 from the not-found handler])
    E -->|path yes, method no| I([405 with Allow header])
    E -->|path and method match| J[Build FilterChain, extract path params]
    J --> K[Filters run in order]
    K --> L[Controller method invoked]
    L --> M{Controller returned a Response?}
    M -->|no| N([500 through the error handler])
    M -->|yes| O([Response written to the exchange])
`,

  "packages": `
flowchart TB
    subgraph demo["com.shavabook:shavabook, the SHAvaBook app"]
        MAIN["Main: wiring and seeding"]
        CTRL["controllers<br/>Auth, Feed, Post, Index, Api"]
        MODELS["models<br/>User, Post, Comment, Vote"]
        VIEWS["views/*.shava + public/ assets"]
    end
    subgraph shava["com.framework:shava, the framework"]
        HTTP["http<br/>Server, Request, Response, Sessions"]
        ROUTING["routing<br/>RouteRegistry, Route, FilterChain, StaticFileHandler"]
        FILTERS["filters<br/>Logging"]
        DATA["data<br/>Model, Database, Query, Mapper, EntityMeta, Schema"]
        ANN["annotations<br/>Controller, Get, Post... and Table, Id, Required"]
        VIEW["view<br/>Transpiler, CLexer, Parser, AST, Resolver"]
    end

    MAIN --> CTRL
    MAIN --> MODELS
    MAIN --> VIEWS
    CTRL --> HTTP
    CTRL --> ROUTING
    CTRL --> DATA
    MODELS --> DATA
    VIEWS --> VIEW
    FILTERS --> ROUTING
    HTTP --> ANN
    DATA --> ANN
`,

  "er": `
erDiagram
    USER ||--o{ POST : writes
    USER ||--o{ COMMENT : writes
    USER ||--o{ VOTE : casts
    POST ||--o{ COMMENT : has
    POST ||--o{ VOTE : has

    USER {
        int id PK
        string username UK
        string password
    }
    POST {
        int id PK
        int user_id FK
        text content
        string created_at
    }
    COMMENT {
        int id PK
        int post_id FK
        int user_id FK
        text content
        string created_at
    }
    VOTE {
        int id PK
        int post_id FK
        int user_id FK
        int value "1 or -1"
    }
`,

  "class-M": classM,
  "class-C": classC,
  "class-V": classV,
};

(async () => {
  const browser = await chromium.launch({ channel: "chrome" });
  const page = await browser.newPage({ deviceScaleFactor: 3 });
  await page.setContent(`<!DOCTYPE html><html><head>
    <style>body{margin:0;background:#ffffff;font-family:Arial,Helvetica,sans-serif}</style>
    <script type="module">
      import mermaid from "https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.esm.min.mjs";
      window.mermaid = mermaid;
      window.ready = true;
    </script></head><body><div id="out"></div></body></html>`);
  await page.waitForFunction("window.ready === true", { timeout: 60000 });
  await page.evaluate(() => {
    mermaid.initialize({
      startOnLoad: false,
      theme: "base",
      themeVariables: {
        primaryColor: "#f8f9fb",
        primaryTextColor: "#1a1f27",
        primaryBorderColor: "#5c6672",
        lineColor: "#5c6672",
        secondaryColor: "#fdf6d8",
        tertiaryColor: "#f6f8fa",
        fontFamily: "Arial, Helvetica, sans-serif",
        fontSize: "16px",
      },
      flowchart: { htmlLabels: true, curve: "basis", useMaxWidth: false },
      sequence: { actorFontFamily: "Arial", noteFontFamily: "Arial", messageFontFamily: "Arial", mirrorActors: false, useMaxWidth: false },
      class: { htmlLabels: true, useMaxWidth: false },
      state: { useMaxWidth: false },
      er: { fontSize: 20, useMaxWidth: false },
    });
  });

  for (const [name, code] of Object.entries(diagrams)) {
    const { svg } = await page.evaluate(async (src) => {
      const { svg } = await window.mermaid.render("g" + Math.random().toString(36).slice(2), src);
      document.getElementById("out").innerHTML = svg;
      const el = document.querySelector("#out svg");
      const vb = el.viewBox.baseVal;
      el.style.maxWidth = "none";
      el.style.width = vb.width + "px";
      el.style.height = vb.height + "px";
      el.setAttribute("width", vb.width);
      el.setAttribute("height", vb.height);
      return { svg: true };
    }, code);
    const el = await page.$("#out svg");
    const box = await el.boundingBox();
    await el.screenshot({ path: path.join(OUT, name + ".png") });
    console.log(name, Math.round(box.width), "x", Math.round(box.height));
  }
  await browser.close();
})();
