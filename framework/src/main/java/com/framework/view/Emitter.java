package com.framework.view;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Walks the AST with a render context and produces HTML.
 * All interpolated output is HTML-escaped by default.
 */
public final class Emitter {

    /** Supplies compiled component files by Capitalized name. */
    public interface ComponentSource {
        Compilation get(String name);
    }

    // elements that must not get a closing tag
    private static final Set<String> VOID_TAGS = Set.of(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "source", "track", "wbr"
    );

    private final ComponentSource components;
    private final Set<String> activeComponents = new HashSet<>(); // circular-include guard

    public Emitter(ComponentSource components) {
        this.components = components;
    }

    /** Renders a compiled page. Front matter becomes the <head>; without it, a fragment. */
    public String renderPage(Compilation page, Map<String, Object> context) {
        StringBuilder sb = new StringBuilder();
        Map<String, Object> ctx = context == null ? Map.of() : context;

        if (page.frontMatter() != null) {
            renderHead(page.frontMatter(), sb);
        }
        renderNodes(page.body(), ctx, sb);

        return sb.toString();
    }

    private void renderHead(FrontMatter fm, StringBuilder sb) {
        sb.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"UTF-8\">\n");
        if (fm.title() != null) sb.append("<title>").append(escape(fm.title())).append("</title>\n");
        if (fm.meta() != null) sb.append("<meta name=\"description\" content=\"").append(escape(fm.meta())).append("\">\n");
        for (String css : fm.css()) {
            sb.append("<link rel=\"stylesheet\" href=\"").append(escape(css)).append("\">\n");
        }
        for (String js : fm.js()) {
            sb.append("<script src=\"").append(escape(js)).append("\"></script>\n");
        }
        sb.append("</head>\n<body>\n");
    }

    // --- Node rendering ---

    private void renderNodes(List<Node> nodes, Map<String, Object> ctx, StringBuilder sb) {
        for (Node node : nodes) {
            renderNode(node, ctx, sb);
        }
    }

    private void renderNode(Node node, Map<String, Object> ctx, StringBuilder sb) {
        switch (node) {
            case TextNode t -> sb.append(escape(t.text()));

            case InterpNode i -> sb.append(escape(stringOf(eval(i.path(), ctx))));

            case ElementNode e -> renderElement(e, ctx, sb);

            case ForNode f -> {
                Object source = eval(f.source(), ctx);
                if (source instanceof Collection<?> items) {
                    for (Object item : items) {
                        renderNodes(f.body(), bind(ctx, f.varName(), item), sb);
                    }
                }
            }

            case IfNode i -> {
                if (isTruthy(eval(i.condition(), ctx))) {
                    renderNodes(i.thenBody(), ctx, sb);
                } else {
                    renderNodes(i.elseBody(), ctx, sb);
                }
            }

            case ComponentNode c -> renderComponent(c, ctx, sb);

            default -> { /* nothing else exists */ }
        }
    }

    private void renderElement(ElementNode e, Map<String, Object> ctx, StringBuilder sb) {
        sb.append('<').append(e.tag());
        for (Attr attr : e.attrs()) {
            sb.append(' ').append(attr.name()).append("=\"")
                .append(escape(stringOf(attr.isPath() ? eval(attr.path(), ctx) : attr.literal())))
                .append('"');
        }
        sb.append('>');

        if (VOID_TAGS.contains(e.tag())) return;

        renderNodes(e.children(), ctx, sb);
        sb.append("</").append(e.tag()).append(">\n");
    }

    private void renderComponent(ComponentNode c, Map<String, Object> ctx, StringBuilder sb) {
        if (!activeComponents.add(c.name())) {
            throw new IllegalStateException("Circular component include: " + c.name());
        }

        try {
            Compilation component = components.get(c.name());
            if (component == null) {
                throw new IllegalStateException("Component not found: " + c.name());
            }

            // bind call arguments to the (a, b) parameter header, positionally
            Map<String, Object> scope = new HashMap<>(ctx);
            List<String> params = component.params();
            for (int i = 0; i < params.size() && i < c.args().size(); i++) {
                scope.put(params.get(i), eval(c.args().get(i), ctx));
            }

            renderNodes(component.body(), scope, sb);
        } finally {
            activeComponents.remove(c.name());
        }
    }

    // --- Context evaluation ---

    /** Walks a.b.c through Maps, then getters, then fields. Unresolved -> null. */
    private Object eval(List<String> path, Map<String, Object> ctx) {
        Object current = ctx;
        for (String segment : path) {
            current = step(current, segment);
            if (current == null) return null;
        }
        return current;
    }

    private Object step(Object current, String name) {
        if (current instanceof Map<?, ?> map) {
            return map.get(name);
        }
        try {
            Method getter = current.getClass().getMethod("get" + Character.toUpperCase(name.charAt(0))
                + (name.length() > 1 ? name.substring(1) : ""));
            return getter.invoke(current);
        } catch (ReflectiveOperationException ignored) {
            // fall through to field access
        }
        try {
            Field field = current.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(current);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private Map<String, Object> bind(Map<String, Object> ctx, String name, Object value) {
        Map<String, Object> scope = new HashMap<>(ctx);
        scope.put(name, value);
        return scope;
    }

    private boolean isTruthy(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return !s.isEmpty();
        if (value instanceof Collection<?> c) return !c.isEmpty();
        if (value instanceof Number n) return n.doubleValue() != 0;
        return true;
    }

    private String stringOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String escape(String s) {
        return s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }
}
