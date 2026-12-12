import { Link } from "react-router-dom";
import { LAYERS, GITHUB_URL } from "../data/api";
import { Prism as SyntaxHighlighter } from "react-syntax-highlighter";
import { oneDark } from "react-syntax-highlighter/dist/esm/styles/prism";

/** The landing page: hero, the three layers as colored cards, quick sample. */
export default function Landing() {
  return (
    <div className="page">
      <header className="hero">
        <img src="/logo.jpeg" alt="SHAva logo" className="hero-logo" />
        <h1>SHAva</h1>
        <p className="tagline">
          An Express.js-style web framework for Java — annotation controllers, a
          Mongoose-like mini-ORM, built on the JDK's built-in HTTP server. JSON via Gson.
        </p>
        <div className="hero-actions">
          <Link className="btn" to="/docs">Read the docs</Link>
          <a className="btn ghost" href={GITHUB_URL} target="_blank" rel="noreferrer">
            GitHub ↗
          </a>
        </div>
      </header>

      <section className="layer-cards">
        {LAYERS.map((layer) => (
          <Link to="/docs" key={layer.id} className="layer-card" style={{ borderTopColor: layer.color }}>
            <span className="layer-badge" style={{ background: layer.color }}>{layer.id}</span>
            <h3>{layer.name}</h3>
            <p>{layer.tagline}</p>
            {layer.inDevelopment && <span className="pill pill-dev">in development</span>}
          </Link>
        ))}
      </section>

      <section className="home-sample">
        <h2>Thirty seconds of SHAva</h2>
        <SyntaxHighlighter language="java" style={oneDark} customStyle={{ borderRadius: "12px", fontSize: "0.88rem" }}>
{`@Controller("/users")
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
}`}
        </SyntaxHighlighter>
      </section>
    </div>
  );
}
