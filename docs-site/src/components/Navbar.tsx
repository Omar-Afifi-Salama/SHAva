import { Link } from "react-router-dom";
import { useTheme } from "../hooks/useTheme";
import { GITHUB_URL } from "../data/api";

export default function Navbar() {
  const { theme, toggle } = useTheme();

  return (
    <nav className="navbar">
      <Link to="/" className="nav-brand">
        <img src="/logo.jpeg" alt="SHAva" />
        <span>SHAva</span>
      </Link>

      <div className="nav-links">
        <Link to="/">Home</Link>
        <Link to="/docs">Docs</Link>
        <a href={GITHUB_URL} target="_blank" rel="noreferrer">GitHub</a>
        <button className="theme-toggle" onClick={toggle} aria-label="Toggle theme">
          {theme === "light" ? "🌙" : "☀️"}
        </button>
      </div>
    </nav>
  );
}
