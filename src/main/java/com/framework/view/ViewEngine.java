package com.framework.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders .shava files from a views directory, resolving Capitalized component
 * calls against a components directory (default: <views>/components).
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
        Compilation page = compileOrThrow(viewsDir.resolve(viewName));
        return render(page, context);
    }

    /** Renders an already-compiled page (also used by the build tool). */
    public String render(Compilation page, Map<String, Object> context) {
        return new Emitter(this::component).renderPage(page, context);
    }

    /** Compiles a file; all errors are collected and reported together. */
    public Compilation compileOrThrow(Path file) {
        Compilation compilation = compile(file);
        if (!compilation.errors().isEmpty()) {
            throw new ShavaCompileException(compilation.errors().report());
        }
        return compilation;
    }

    private Compilation compile(Path file) {
        try {
            Transpiler transpiler = Transpiler.fromFile(file);
            return transpiler.compile();
        } catch (IOException e) {
            throw new ShavaCompileException(file + ": cannot read view file (" + e.getMessage() + ")");
        }
    }

    private Compilation component(String name) {
        return componentCache.computeIfAbsent(name, n -> {
            Path file = componentsDir.resolve(n + ".shava");
            Compilation compilation = compileOrThrow(file);
            if (!compilation.isComponent()) {
                throw new ShavaCompileException(file + ": components must declare a (param, ...) header");
            }
            return compilation;
        });
    }
}
