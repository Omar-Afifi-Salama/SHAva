package com.framework.view;

import java.util.Objects;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;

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

public final class Transpiler {
    private final String sourceCode;
    private static final BinaryUnit MAX_FILE_SIZE_UNIT = BinaryUnit.MiB; // get unit size as enum
    private static final int MAX_FILE_SIZE_AMOUNT = 16; // get amount of above size
    private static final long MAX_FILE_SIZE_BYTES = MAX_FILE_SIZE_AMOUNT * MAX_FILE_SIZE_UNIT.bytes; // get total size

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
            throw new IOException("File " + absPath + " exceeds maximum size limit of " + MAX_FILE_SIZE_AMOUNT + " " + MAX_FILE_SIZE_UNIT.label);
        }

        return new Transpiler((Files.readString(absPath)));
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
        Lexer lexer;

        if (type == LexType.CLexer) {
            lexer = new CLexer(sourceCode);
        } else {
            throw new IllegalArgumentException("Invalid Lexer type " + type);
        }

        LexList lexList = lexer.lex();
        if (!lexList.errors().isEmpty()) {
            for (LexError error : lexList.errors()) {
                System.out.println(error);
            }
            System.exit(1);
        }

        Parser parser = new Parser(lexList.tokens());
        List<Stmt> stmts = parser.parse();

        /*
        Resolver resolver = new Resolver(stmts);
        String transpiledCode = resolver.resolve();

        return transpiledCode;
        */
        return "";
    }

    public void write(Path filePath, String contents) throws IOException {
        Objects.requireNonNull(filePath, "File path cannot be null");
        Objects.requireNonNull(contents, "File contents cannot be null");

        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.writeString(filePath, contents);
    }

    public void write(Path filePath) throws IOException {
        Objects.requireNonNull(filePath, "File path cannot be null");
        String contents = transpile(LexType.CLexer);
        write(filePath, contents);
    }

    public void write(String filename) throws IOException {
        Objects.requireNonNull(filename, "Filename cannot be null");

        if (filename.isBlank()) {
            throw new IllegalArgumentException("Filename cannot be blank");
        }
        write(Path.of(filename));
    }
}
