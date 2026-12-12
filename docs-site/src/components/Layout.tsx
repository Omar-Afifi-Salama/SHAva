import { Outlet, Link } from "react-router-dom";
import { LAYERS, GITHUB_URL } from "../data/api";

/**
 * Shared chrome: sticky sidebar with the layer/class tree, GitHub link,
 * and the routed page outlet.
 */
export default function Layout() {
  return (
    <div className="layout">
      <aside className="sidebar">
        <Link to="/" className="brand">
          <img src="/logo.jpeg" alt="SHAva" className="brand-logo" />
          <span>SHAva docs</span>
        </Link>

        <nav className="tree">
          <Link to="/docs" className="tree-root">Overview</Link>
          {LAYERS.map((layer) => (
            <div key={layer.id} className="tree-group">
              <div className="tree-layer" style={{ borderLeftColor: layer.color }}>
                <span className="tree-layer-id" style={{ color: layer.color }}>{layer.id}</span>
                {layer.name}
                {layer.inDevelopment && <span className="pill pill-dev">in dev</span>}
              </div>
              {layer.classes.map((cls) => (
                <Link
                  key={cls.name}
                  to={`/docs/${layer.id.toLowerCase()}/${cls.name.toLowerCase()}`}
                  className="tree-class"
                >
                  {cls.name}
                  {cls.internal && <span className="pill pill-internal">internal</span>}
                </Link>
              ))}
            </div>
          ))}
        </nav>

        <a className="sidebar-github" href={GITHUB_URL} target="_blank" rel="noreferrer">
          GitHub ↗
        </a>
      </aside>

      <main>
        <Outlet />
        <footer className="footer">
          <p>
            SHAva · Apache-2.0 · built by Omar Afifi &amp; George Onsy ·{" "}
            <a href={GITHUB_URL} target="_blank" rel="noreferrer">github.com/Omar-Afifi-Salama/SHAva</a>
          </p>
        </footer>
      </main>
    </div>
  );
}
