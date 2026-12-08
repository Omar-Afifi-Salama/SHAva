package com.framework.view;

import java.nio.file.Path;
import java.io.IOException;

public final class CLexer extends Lexer {
    public CLexer(String sourceCode) {
        super(sourceCode);
    }

    public static CLexer fromFile(Path filePath) throws IOException {
        return Lexer.fromFile(filePath, (sourceCode) -> new CLexer(sourceCode));
    }

    public static CLexer fromFile(String filename) throws IOException {
        return Lexer.fromFile(filename, (sourceCode) -> new CLexer(sourceCode));
    }
}
