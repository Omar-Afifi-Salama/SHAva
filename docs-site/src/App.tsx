import { Routes, Route } from "react-router-dom";
import Layout from "./components/Layout";
import Landing from "./pages/Landing.jsx";
import DocsHome from "./pages/DocsHome.jsx";
import ClassDoc from "./pages/ClassDoc.jsx";

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<Landing />} />
        <Route path="/docs" element={<DocsHome />} />
        <Route path="/docs/:layer/:className" element={<ClassDoc />} />
      </Route>
    </Routes>
  );
}
