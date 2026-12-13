import { NavLink, Outlet } from "react-router-dom";
import Navbar from "./Navbar";
import { LAYERS, GITHUB_URL } from "../data/api";

/** Shared chrome: navbar, layer/class tree sidebar with active highlighting. */
export default function Layout() {
  return (
    <div className="shell">
      <Navbar />

      <div className="layout">
        <aside className="sidebar">
          <nav className="tree">
            <NavLink to="/" end className="tree-root">Home</NavLink>
            <NavLink to="/docs" end className="tree-root">Overview</NavLink>

            {LAYERS.map((layer) => (
              <div key={layer.id} className="tree-group">
                <div className="tree-layer" style={{ borderLeftColor: layer.color }}>
                  <span className="tree-layer-id" style={{ color: layer.color }}>{layer.id}</span>
                  {layer.name}
                </div>
                {layer.classes.map((cls) => (
                  <NavLink
                    key={cls.name}
                    to={`/docs/${layer.id.toLowerCase()}/${cls.name.toLowerCase()}`}
                    className={({ isActive }) =>
                      `tree-class${isActive ? " active" : ""}`
                    }
                  >
                    {cls.name}
                    {cls.internal && <span className="internal-label">(internal)</span>}
                  </NavLink>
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
    </div>
  );
}
