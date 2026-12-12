import { Link } from "react-router-dom";
import { LAYERS } from "../data/api";

/**
 * Docs home: one ribbon-colored section per layer, each with a table of
 * all its classes. Internal classes are marked.
 */
export default function DocsHome() {
  return (
    <div className="page">
      <header className="docs-head">
        <h1>API reference</h1>
        <p className="tagline">
          Everything in the framework, grouped by MVC layer. Classes marked{" "}
          <span className="pill pill-internal">internal</span> are framework machinery —
          you use them indirectly, through the public API.
        </p>
      </header>

      {LAYERS.map((layer) => (
        <section key={layer.id} className="layer-section" style={{ borderTopColor: layer.color }}>
          <div className="layer-head">
            <span className="layer-badge" style={{ background: layer.color }}>{layer.id}</span>
            <h2>{layer.name}</h2>
            {layer.inDevelopment && <span className="pill pill-dev">in development</span>}
          </div>
          <p className="layer-tagline">{layer.tagline}</p>

          <table className="api-table">
            <thead>
              <tr>
                <th>Class</th>
                <th>Kind</th>
                <th>Purpose</th>
              </tr>
            </thead>
            <tbody>
              {layer.classes.map((cls) => (
                <tr key={cls.name}>
                  <td>
                    <Link to={`/docs/${layer.id.toLowerCase()}/${cls.name.toLowerCase()}`} className="class-link">
                      {cls.name}
                    </Link>
                    {cls.internal && <span className="pill pill-internal">internal</span>}
                  </td>
                  <td className="kind-cell">{cls.kind}</td>
                  <td>{cls.purpose}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      ))}
    </div>
  );
}
