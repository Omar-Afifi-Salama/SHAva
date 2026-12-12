package com.framework.view;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects every error found while compiling one source file, then reports
 * them all at once: file:line:col, message, and the offending source line.
 * Better than failing on the first error and fixing one at a time.
 */
public final class ErrorList {

    private final String file;
    private final String source;
    private final List<LexError> errors = new ArrayList<>();

    public ErrorList(String file, String source) {
        this.file = file;
        this.source = source;
    }

    public void add(int line, int col, String message) {
        errors.add(new LexError(line, col, message));
    }

    public void addAll(ErrorList other) {
        errors.addAll(other.all());
    }

    public boolean isEmpty() {
        return errors.isEmpty();
    }

    public List<LexError> all() {
        return List.copyOf(errors);
    }

    /** Formats every error with a caret snippet of the offending line. */
    public String report() {
        StringBuilder sb = new StringBuilder();

        sb.append(file).append(": ").append(errors.size()).append(" error(s)\n");

        for (LexError error : errors) {
            sb.append("  ").append(file).append(':')
                .append(error.line()).append(':').append(error.col())
                .append(": ").append(error.message()).append('\n');

            String lineText = lineText(error.line());
            if (lineText != null) {
                sb.append("    | ").append(lineText).append('\n');
                sb.append("    | ");
                sb.append(" ".repeat(Math.max(0, error.col() - 1))).append("^\n");
            }
        }

        return sb.toString();
    }

    private String lineText(int line) {
        String[] lines = source.split("\n", -1);
        if (line < 1 || line > lines.length) return null;
        return lines[line - 1];
    }
}
