package com.framework.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * Per-source pipeline: .shava text -> Lexer -> Parser -> Compilation.
 * The Emitter runs later, with a render context, producing HTML.
 */
public final class Transpiler {

    private static final long MAX_FILE_SIZE_BYTES = 16L * 1024 * 1024; // 16 MiB

    private final String fileName;
    private final String sourceCode;

    public Transpiler(String fileName, String sourceCode) {
        this.fileName = fileName;
        this.sourceCode = sourceCode;
    }

    public static Transpiler fromFile(Path filePath) throws IOException {
        Path absPath = filePath.toRealPath();

        BasicFileAttributes attrs = Files.readAttributes(absPath, BasicFileAttributes.class);
        if (!attrs.isRegularFile()) {
            throw new IOException(absPath + " is not a regular file");
        }
        if (attrs.size() > MAX_FILE_SIZE_BYTES) {
            throw new IOException("File " + absPath + " exceeds the 16 MiB size limit");
        }

        return new Transpiler(absPath.toString(), Files.readString(absPath));
    }

    /** Lex + parse. Syntax errors are collected, not thrown: check compilation.errors(). */
    public Compilation compile() {
        ErrorList errors = new ErrorList(fileName, sourceCode);
        LexList tokens = new Lexer(sourceCode, errors).lex();
        return new Parser(tokens.tokens(), errors).parse();
    }
}
