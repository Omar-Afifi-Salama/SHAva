<div align="center">
  <img src="docs/assets/SHAva_Logo.jpeg" width="420" alt="SHAva">
  <h3>An Express.js-style web framework for Java</h3>
  <p>Annotation controllers · Mongoose-like mini-ORM · built on the JDK's built-in HTTP server · JSON via Gson</p>
</div>

![License](https://img.shields.io/badge/license-Apache%202.0-f5f467?style=flat-square&labelColor=0d1117)
![Java](https://img.shields.io/badge/Java-21-f5f467?style=flat-square&labelColor=0d1117)
![Maven](https://img.shields.io/badge/Maven-multi--module-f5f467?style=flat-square&labelColor=0d1117)
![Version](https://img.shields.io/badge/version-0.1.0-f5f467?style=flat-square&labelColor=0d1117)
![Layer](https://img.shields.io/badge/MVC-ready-f5f467?style=flat-square&labelColor=0d1117)

---

## Quick start

```bash
git clone https://github.com/Omar-Afifi-Salama/SHAva.git && cd SHAva
./run_demo.sh        # builds both modules, seeds data, serves on :3000
```

Log in at `http://localhost:3000` with **omar / password123** or **george / password123** — a seeded social feed with posts, comments and toggleable votes.

## Use the framework

```xml
<dependency>
    <groupId>com.framework</groupId>
    <artifactId>shava</artifactId>
    <version>0.1.0</version>
</dependency>
```

```java
@Table("users")
public class User extends Model<User> {
    @Id private int id;
    @Required private String username;
    @Required private String password;
    public User() {}
}

@Controller("/users")
public class UserController {

    @Get("/:id")
    public Response show(Request req) {
        return Response.json(Model.find(User.class, Integer.parseInt(req.param("id"))).orElse(null));
    }

    @Post("/")
    public Response create(Request req) {
        User user = Mapper.bind(User.class, req.getBodyParams()); // @Required validated
        user.save();                                              // id written back
        return Response.redirect("/users/" + user.getId());
    }
}
```

## Modules

| Module | Artifact | Purpose |
|---|---|---|
| `framework/` | `com.framework:shava` | The library — HTTP, routing, model layer, sessions, logging |
| `shavabook/` | `com.shavabook:shavabook` | SHAvaBook example app (not published) |

## Documentation

The full documentation site (React + Vite + TypeScript) lives in [`docs-site/`](docs-site/) — build it with `pnpm install && pnpm run build`, deploy on Vercel. Diagrams: [`docs/UML.md`](docs/UML.md).

## License

Apache License 2.0 — see [LICENSE](LICENSE). © 2026 Omar Afifi and George Onsy.
