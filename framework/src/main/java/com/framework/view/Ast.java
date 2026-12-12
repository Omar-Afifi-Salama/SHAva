package com.framework.view;

import java.util.ArrayList;
import java.util.List;

/**
 * The .shava AST. One file, one purpose per record.
 */
interface Node {}

/** Literal text in quotes. */
record TextNode(String text) implements Node {}

/** ${user.name} — resolved against the render context at emit time. */
record InterpNode(List<String> path) implements Node {}

/** Attribute value: either a literal (already unescaped) or a context path. */
record Attr(String name, String literal, List<String> path) {

    static Attr ofLiteral(String name, String literal) {
        return new Attr(name, literal, null);
    }

    static Attr ofPath(String name, List<String> path) {
        return new Attr(name, null, path);
    }

    boolean isPath() {
        return path != null;
    }
}

/** HTML element: lowercase tag, attributes, children. */
record ElementNode(String tag, List<Attr> attrs, List<Node> children) implements Node {}

/** for item in list: iterate a context list, binding the loop variable. */
record ForNode(String varName, List<String> source, List<Node> body) implements Node {}

/** if path / else: truthiness check on a context path. */
record IfNode(List<String> condition, List<Node> thenBody, List<Node> elseBody) implements Node {}

/** Capitalized call: look up Name.shava in the components directory. */
record ComponentNode(String name, List<List<String>> args) implements Node {}

/** Page front matter (--- block): only pages have one, components do not. */
record FrontMatter(String title, String meta, List<String> css, List<String> js) {

    static FrontMatter empty() {
        return new FrontMatter(null, null, List.of(), List.of());
    }

    /** Parses the raw --- block: `key: "value"` lines, and `key:` followed by quoted item lines. */
    static FrontMatter parse(String raw, ErrorList errors) {
        String title = null, meta = null;
        List<String> css = new ArrayList<>();
        List<String> js = new ArrayList<>();
        String lastKey = null;

        for (String line : raw.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            int colon = trimmed.indexOf(':');
            if (colon < 0) {
                if (trimmed.startsWith("\"") && lastKey != null) {
                    item(listFor(lastKey, css, js), trimmed);
                    continue;
                }
                errors.add(1, 1, "Invalid front matter line: " + trimmed);
                continue;
            }

            String key = trimmed.substring(0, colon).trim();
            String value = trimmed.substring(colon + 1).trim();
            lastKey = key;

            if (value.isEmpty()) continue; // list key: items follow as quoted lines
            if (!value.startsWith("\"")) {
                errors.add(1, 1, "Front matter values must be quoted: " + key);
                continue;
            }

            switch (key) {
                case "title" -> title = unquote(value);
                case "meta" -> meta = unquote(value);
                case "css", "js" -> item(listFor(key, css, js), value);
                default -> { /* unknown keys are ignored */ }
            }
        }

        return new FrontMatter(title, meta, List.copyOf(css), List.copyOf(js));
    }

    private static List<String> listFor(String key, List<String> css, List<String> js) {
        return key.equals("css") ? css : js;
    }

    private static void item(List<String> list, String quoted) {
        list.add(unquote(quoted));
    }

    private static String unquote(String quoted) {
        String value = quoted.trim();
        if (value.startsWith("\"")) value = value.substring(1);
        if (value.endsWith("\"") && !value.endsWith("\\\"")) value = value.substring(0, value.length() - 1);
        return value.replace("\\\"", "\"").replace("\\\\", "\\");
    }
}

/** Result of compiling one .shava source file. */
record Compilation(FrontMatter frontMatter, List<String> params, List<Node> body, ErrorList errors) {

    boolean isComponent() {
        return params != null;
    }
}
