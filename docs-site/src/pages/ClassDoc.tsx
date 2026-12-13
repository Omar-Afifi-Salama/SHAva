import { useParams, Link } from "react-router-dom";
import { findClass, LAYERS, GITHUB_URL } from "../data/api";
import { useTheme } from "../hooks/useTheme";
import { Prism as SyntaxHighlighter } from "react-syntax-highlighter";
import { oneDark, oneLight } from "react-syntax-highlighter/dist/esm/styles/prism";

/** One class per page: layer ribbon, member tables, highlighted example. */
export default function ClassDoc() {
  const { layer: layerId = "", className = "" } = useParams();
  const { theme } = useTheme();
  const cls = findClass(layerId, className);

  if (!cls) {
    return (
      <div className="page">
        <h1>Not found</h1>
        <p>
          No class <code>{className}</code> in layer <code>{layerId.toUpperCase()}</code>.{" "}
          <Link to="/docs">Back to the API reference</Link>.
        </p>
      </div>
    );
  }

  const layer = LAYERS.find((l) => l.id === cls.layer)!;

  return (
    <div className="page">
      <nav className="crumbs">
        <Link to="/docs">API reference</Link> / <span style={{ color: layer.color }}>{layer.name}</span> / {cls.name}
      </nav>

      <header className="class-head" style={{ borderTopColor: layer.color }}>
        <div className="class-title">
          <span className="layer-badge" style={{ background: layer.color }}>{layer.id}</span>
          <h1>{cls.name}</h1>
          <span className="kind-cell">{cls.kind}</span>
          {cls.internal && <span className="internal-label">(internal)</span>}
          {layer.inDevelopment && <span className="dev-note">planned</span>}
        </div>
        <p className="tagline">{cls.purpose}</p>
        {cls.extends && <p className="meta">extends <code>{cls.extends}</code></p>}
        {cls.implements && (
          <p className="meta">implements <code>{cls.implements.join(", ")}</code></p>
        )}
      </header>

      {cls.fields.length > 0 && (
        <section>
          <h2>Attributes</h2>
          <table className="api-table">
            <thead>
              <tr><th>Signature</th><th>Description</th></tr>
            </thead>
            <tbody>
              {cls.fields.map((m) => (
                <tr key={m.sig}>
                  <td className="sig-cell"><code>{m.sig}</code></td>
                  <td>{m.desc}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}

      <section>
        <h2>Methods</h2>
        <table className="api-table">
          <thead>
            <tr><th>Signature</th><th>Description</th></tr>
          </thead>
          <tbody>
            {cls.methods.map((m) => (
              <tr key={m.sig}>
                <td className="sig-cell"><code>{m.sig}</code></td>
                <td>{m.desc}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section>
        <h2>Example</h2>
        <SyntaxHighlighter
          language="java"
          style={theme === "dark" ? oneDark : oneLight}
          customStyle={{ borderRadius: "12px", fontSize: "0.88rem" }}
        >
          {cls.example}
        </SyntaxHighlighter>
      </section>

      <section className="siblings">
        <h2>More in {layer.name}</h2>
        <div className="pill-row">
          {layer.classes
            .filter((c) => c.name !== cls.name)
            .map((c) => (
              <Link key={c.name} to={`/docs/${layer.id.toLowerCase()}/${c.name.toLowerCase()}`} className="pill-link">
                {c.name}
                {c.internal && <span className="internal-label"> (internal)</span>}
              </Link>
            ))}
        </div>
        <p className="meta">
          Source: <a href={`${GITHUB_URL}/tree/main/framework/src/main/java/com/framework`} target="_blank" rel="noreferrer">
            framework/src/main/java/com/framework
          </a>
        </p>
      </section>
    </div>
  );
}
