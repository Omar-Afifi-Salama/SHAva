package com.framework.view;

import java.util.ArrayList;
import java.util.List;

/**
 * The .shava lexer (Python-style: indentation is structure).
 * Produces a flat token stream with NEWLINE/INDENT/DEDENT structure tokens,
 * a raw FRONT_MATTER token for --- blocks, and DOLLAR_BRACE ... RIGHT_BRACE
 * for ${...} interpolation.
 */
public final class Lexer {

    private final String sourceCode;
    private final int codeLength;
    private final ErrorList errors;
    private final List<Token> tokens = new ArrayList<>();
    private final List<Integer> indents = new ArrayList<>(List.of(0));

    private int current = 0;   // index of the next character
    private int line = 1;
    private int col = 1;       // column of `current`
    private int start = 0;     // index where the current token starts
    private int startCol = 1;  // column where the current token starts
    private boolean atLineStart = true;

    // front-matter capture state (--- block)
    private boolean capturingFrontMatter = false;
    private final StringBuilder frontMatter = new StringBuilder();

    public Lexer(String sourceCode, ErrorList errors) {
        this.sourceCode = sourceCode;
        this.codeLength = sourceCode.length();
        this.errors = errors;
    }

    public LexList lex() {
        while (!done()) {
            if (atLineStart) {
                handleLineStart();
            } else {
                scanToken();
            }
        }

        if (capturingFrontMatter) {
            error("Unclosed front matter: missing closing ---");
        }

        while (indents.size() > 1) {
            indents.removeLast();
            addToken(TokenType.DEDENT, null);
        }
        addToken(TokenType.EOF, null);
        return new LexList(tokens);
    }

    // --- Line starts: indentation, blank/comment lines, front matter ---

    private void handleLineStart() {
        int width = 0;
        while (peek() == ' ' || peek() == '\t') {
            width += indentWidth(peek());
            advance();
        }

        if (peek() == '\n') { // blank line: skip entirely
            advance();
            return;
        }
        if (peek() == '#') { // comment line: skip entirely (no indent impact)
            skipRestOfLine();
            return;
        }

        if (capturingFrontMatter) {
            if (isFrontMatterDelimiter()) {
                consumeFrontMatterDelimiter();
                capturingFrontMatter = false;
                addToken(TokenType.FRONT_MATTER, frontMatter.toString());
            } else {
                appendFrontMatterLine();
            }
            return;
        }

        if (isFrontMatterDelimiter()) {
            consumeFrontMatterDelimiter();
            capturingFrontMatter = true;
            frontMatter.setLength(0);
            return;
        }

        // real content line: emit NEWLINE + INDENT/DEDENT structure tokens
        addToken(TokenType.NEWLINE, null);
        updateIndents(width);
        atLineStart = false;
    }

    private void appendFrontMatterLine() {
        while (!done() && peek() != '\n') {
            frontMatter.append(advance());
        }
        frontMatter.append('\n');
    }

    private void consumeFrontMatterDelimiter() {
        advance();
        advance();
        advance();
        skipRestOfLine();
    }

    private boolean isFrontMatterDelimiter() {
        return peek() == '-' && current + 2 < codeLength
            && sourceCode.charAt(current + 1) == '-'
            && sourceCode.charAt(current + 2) == '-';
    }

    private void updateIndents(int width) {
        int last = indents.getLast();

        if (width > last) {
            indents.add(width);
            addToken(TokenType.INDENT, null);
        } else if (width < last) {
            while (indents.getLast() > width) {
                indents.removeLast();
                addToken(TokenType.DEDENT, null);
            }
            if (indents.getLast() != width) {
                error("Indentation does not match any outer level");
                indents.add(width);
            }
        }
    }

    // --- Token scanning (mid-line) ---

    private void scanToken() {
        startToken();
        char c = advance();

        switch (c) {
            case ' ', '\t', '\r' -> { /* whitespace between tokens */ }

            case '\n' -> atLineStart = true;

            case '"' -> scanString();

            case '(' -> addToken(TokenType.LEFT_PAREN, "(");
            case ')' -> addToken(TokenType.RIGHT_PAREN, ")");
            case ',' -> addToken(TokenType.COMMA, ",");
            case ':' -> addToken(TokenType.COLON, ":");
            case '.' -> addToken(TokenType.DOT, ".");
            case '}' -> addToken(TokenType.RIGHT_BRACE, "}");

            case '$' -> {
                if (match('{')) {
                    addToken(TokenType.DOLLAR_BRACE, "${");
                } else {
                    error("Expected '{' after '$' (interpolation is ${...})");
                }
            }

            case '#' -> skipRestOfLine(); // inline comment

            case '-' -> error("Unexpected '-' (--- is only valid as a front-matter delimiter)");

            default -> {
                if (Character.isJavaIdentifierStart(c)) {
                    scanIdentifier();
                } else if (Character.isDigit(c)) {
                    scanNumber();
                } else {
                    error("Unexpected character: '" + c + "'");
                }
            }
        }
    }

    private void scanString() {
        StringBuilder literal = new StringBuilder();
        boolean closed = false;

        while (!done()) {
            char c = peek();
            if (c == '\n') {
                error("Unterminated string");
                return;
            }
            advance();

            if (c == '"') {
                closed = true;
                break;
            }
            if (c == '\\') {
                literal.append(escape());
            } else {
                literal.append(c);
            }
        }

        if (!closed) {
            error("Unterminated string at end of file");
        }
        addToken(TokenType.STRING, literal.toString());
    }

    private char escape() {
        if (done()) {
            error("Unterminated escape sequence");
            return '\0';
        }
        char e = advance();
        return switch (e) {
            case 'n' -> '\n';
            case 't' -> '\t';
            case 'r' -> '\r';
            case '"' -> '"';
            case '\\' -> '\\';
            default -> {
                error("Unknown escape sequence: \\" + e);
                yield e;
            }
        };
    }

    private void scanIdentifier() {
        // '-' is included so attribute names like data-id scan as one token
        while (!done() && (Character.isLetterOrDigit(peek()) || peek() == '_' || peek() == '-')) {
            advance();
        }
        String literal = sourceCode.substring(start, current);

        TokenType type = switch (literal) {
            case "if" -> TokenType.IF;
            case "else" -> TokenType.ELSE;
            case "for" -> TokenType.FOR;
            case "in" -> TokenType.IN;
            default -> TokenType.IDENTIFIER;
        };
        addToken(type, literal);
    }

    private void scanNumber() {
        while (!done() && Character.isDigit(peek())) advance();

        if (peek() == '.' && current + 1 < codeLength && Character.isDigit(sourceCode.charAt(current + 1))) {
            advance(); // '.'
            while (!done() && Character.isDigit(peek())) advance();
            addToken(TokenType.DOUBLE, sourceCode.substring(start, current));
        } else {
            addToken(TokenType.INT, sourceCode.substring(start, current));
        }
    }

    // --- Position helpers ---

    private boolean done() {
        return current >= codeLength;
    }

    private char peek() {
        return done() ? '\0' : sourceCode.charAt(current);
    }

    private char advance() {
        char c = sourceCode.charAt(current++);
        if (c == '\n') {
            line++;
            col = 1;
        } else {
            col++;
        }
        return c;
    }

    private boolean match(char expected) {
        if (done() || peek() != expected) return false;
        advance();
        return true;
    }

    private void skipRestOfLine() {
        while (!done() && peek() != '\n') advance();
    }

    private void startToken() {
        start = current;
        startCol = col;
    }

    private void addToken(TokenType type, String literal) {
        tokens.add(new Token(type, literal, line, startCol));
    }

    private void error(String message) {
        errors.add(line, startCol, message);
    }

    private int indentWidth(char c) {
        return c == '\t' ? 4 : 1;
    }
}
