package com.framework.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Static site builder for .shava views (the "React + Vite" mode):
 * every page (no param header) in <viewsDir> becomes a .html file in <outDir>;
 * components (param header) are pulled in through references, never emitted.
 *
 * Usage: java com.framework.view.ShavaBuild <viewsDir> <outDir>
 *   or:  mvn exec:java -Dexec.mainClass="com.framework.view.ShavaBuild" -Dexec.arguments="views dist"
 */
public final class ShavaBuild {

    private ShavaBuild() {}

    public static void main(String[] args) throws IOException {
        banner();

        if (args.length != 2) {
            System.err.println("Usage: ShavaBuild <viewsDir> <outDir>");
            System.exit(1);
        }

        Path viewsDir = Path.of(args[0]);
        Path outDir = Path.of(args[1]);
        Files.createDirectories(outDir);

        ViewEngine engine = new ViewEngine(viewsDir.toString());
        List<String> failures = new ArrayList<>();
        int pages = 0;

        try (Stream<Path> files = Files.walk(viewsDir)) {
            for (Path file : files.filter(ShavaBuild::isPage).toList()) {
                try {
                    Compilation page = engine.compile(file);
                    if (page.isComponent()) continue; // components are only pulled in by pages

                    Path relative = viewsDir.relativize(file);
                    Path target = outDir.resolve(
                        relative.toString().replaceAll("\\.shava$", ".html")
                    );
                    Files.createDirectories(target.getParent());
                    Files.writeString(target, engine.render(page, null));
                    pages++;
                } catch (ShavaCompileException e) {
                    failures.add(e.report);
                }
            }
        }

        if (!failures.isEmpty()) {
            System.err.println("Build failed — " + failures.size() + " file(s) with errors:\n");
            failures.forEach(System.err::println);
            System.exit(1);
        }

        System.out.println("Built " + pages + " page(s) into " + outDir);
    }

    private static boolean isPage(Path path) {
        if (!path.toString().endsWith(".shava")) return false;
        for (Path part : path) { // any directory segment named "components" holds components
            if (part.toString().equals("components")) return false;
        }
        return true;
    }

    private static void banner() {
        String yellow = "\u001B[38;5;228m";
        String reset = "\u001B[0m";

        System.out.println(
            yellow +
                """
                  ██████╗ ██╗  ██╗ █████╗ ██╗   ██╗ █████╗
                 ██╔═════╝██║  ██║██╔══██╗██║   ██║██╔══██╗
                 ███████╗ ███████║███████║██║   ██║███████║
                 ╚════██║ ██╔══██║██╔══██║╚██╗ ██╔╝██╔══██║
                 ██████╔╝ ██║  ██║██║  ██║ ╚████╔╝ ██║  ██║
                 ╚═════╝  ╚═╝  ╚═╝╚═╝  ╚═╝  ╚═══╝  ╚═╝  ╚═╝
                """ +
                reset +
                "  .shava -> static html, like React + Vite\n"
        );
    }
}
