package com.framework.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;

enum BinaryUnit {
    B("B", 1L),
    KiB("KiB", 1L << 10),
    MiB("MiB", 1L << 20),
    GiB("GiB", 1L << 30);

    public final String label;
    public final long bytes;

    BinaryUnit(String label, long bytes) {
        this.label = label;
        this.bytes = bytes;
    }
}

enum LexType {
    CLexer
}

/**
 * Entry point of the .shava pipeline:
 * source text -> Lexer (tokens) -> Parser -> Analyzer -> Emitter -> HTML.
 * Only the lexing stage is implemented so far.
 */
public final class Transpiler {
    private static final BinaryUnit MAX_FILE_SIZE_UNIT = BinaryUnit.MiB;
    private static final int MAX_FILE_SIZE_AMOUNT = 16;
    private static final long MAX_FILE_SIZE_BYTES = MAX_FILE_SIZE_AMOUNT * MAX_FILE_SIZE_UNIT.bytes;

    private final String sourceCode;

    public Transpiler(String sourceCode) {
        this.sourceCode = Objects.requireNonNull(sourceCode, "Source code cannot be null");
    }

    public static Transpiler fromFile(Path filePath) throws IOException {
        Objects.requireNonNull(filePath, "File path cannot be null");

        Path absPath = filePath.toRealPath();

        BasicFileAttributes attrs = Files.readAttributes(absPath, BasicFileAttributes.class);
        if (!attrs.isRegularFile()) {
            throw new IOException(absPath + " is not a regular file");
        }

        long fileSize = attrs.size();
        if (fileSize > MAX_FILE_SIZE_BYTES) {
            throw new IOException("File " + absPath + " exceeds maximum size limit of "
                + MAX_FILE_SIZE_AMOUNT + " " + MAX_FILE_SIZE_UNIT.label);
        }

        return new Transpiler(Files.readString(absPath));
    }

    public static Transpiler fromFile(String filename) throws IOException {
        Objects.requireNonNull(filename, "Filename cannot be null");

        if (filename.isBlank()) {
            throw new IllegalArgumentException("Filename cannot be blank");
        }

        return Transpiler.fromFile(Path.of(filename));
    }

    public String transpile(LexType type) {
        Objects.requireNonNull(type, "LexType cannot be null");

        if (type != LexType.CLexer) {
            throw new IllegalArgumentException("Unsupported lexer type: " + type);
        }

        Lexer lexer = new CLexer(sourceCode);
        LexList tokens = lexer.lex();

        // TODO: Parser -> Analyzer -> Emitter stages produce the final HTML.
        return "";
    }
}
