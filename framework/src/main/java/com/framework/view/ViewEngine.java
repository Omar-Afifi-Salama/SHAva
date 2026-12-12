package com.framework.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The .shava pipeline: file -> Lexer -> Parser -> Compilation -> Emitter -> HTML.
 * Renders views from a views directory, resolving Capitalized component calls
 * against a components directory (default: <views>/components).
 */
public class ViewEngine {

    private final Path viewsDir;
    private final Path componentsDir;
    private final Map<String, Compilation> componentCache = new ConcurrentHashMap<>();

    public ViewEngine(String viewsDir) {
        this(viewsDir, null);
    }

    public ViewEngine(String viewsDir, String componentsDir) {
        this.viewsDir = Path.of(viewsDir);
        this.componentsDir = Path.of(componentsDir != null ? componentsDir : viewsDir + "/components");
    }

    /** Default engine: views/ with views/components/, overridable via -Dshava.views.dir / -Dshava.components.dir. */
    public static ViewEngine withDefaults() {
        String views = System.getProperty("shava.views.dir", "views");
        String components = System.getProperty("shava.components.dir");
        return new ViewEngine(views, components);
    }

    /** Compiles and renders one view file (e.g. "notes.shava") with the given context. */
    public String render(String viewName, Map<String, Object> context) {
        return render(compile(viewsDir.resolve(viewName)), context);
    }

    /** Renders an already-compiled page (also used by the build tool). */
    public String render(Compilation page, Map<String, Object> context) {
        return new Emitter(this::component).renderPage(page, context);
    }

    /** Lex + parse one file; all collected errors are reported together (throws). */
    public Compilation compile(Path file) {
        String source;
        try {
            source = Files.readString(file.toRealPath());
        } catch (IOException e) {
            throw new ShavaCompileException(file + ": cannot read view file (" + e.getMessage() + ")");
        }

        ErrorList errors = new ErrorList(file.toString(), source);
        LexList tokens = new Lexer(source, errors).lex();
        Compilation compilation = new Parser(tokens.tokens(), errors).parse();

        if (!compilation.errors().isEmpty()) {
            throw new ShavaCompileException(errors.report());
        }
        return compilation;
    }

    private Compilation component(String name) {
        return componentCache.computeIfAbsent(name, n -> {
            Path file = componentsDir.resolve(n + ".shava");
            Compilation compilation = compile(file);
            if (!compilation.isComponent()) {
                throw new ShavaCompileException(file + ": components must declare a (param, ...) header");
            }
            return compilation;
        });
    }
}
