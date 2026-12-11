package com.framework.view;

import java.util.Objects;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

abstract class Lexer {
    protected final String sourceCode;
    protected final int codeLength;

    protected final List<Token> tokens = new ArrayList<>();
    protected final List<LexError> lexErrors = new ArrayList<>();
    protected int current = 0, line = 1;

    private static final Map<String, TokenType> keywords = Map.ofEntries(
        Map.entry("true", TokenType.TRUE),
        Map.entry("false", TokenType.FALSE),
        Map.entry("if", TokenType.IF),
        Map.entry("elif", TokenType.ELSE_IF),
        Map.entry("else", TokenType.ELSE),
        Map.entry("for", TokenType.FOR),
        Map.entry("while", TokenType.WHILE),
        Map.entry("mut", TokenType.MUTABLE),
        Map.entry("in", TokenType.IN),
        Map.entry("return", TokenType.RETURN),
        Map.entry("fn", TokenType.FUNCTION),
        Map.entry("int", TokenType.INT_KEYWORD),
        Map.entry("double", TokenType.DOUBLE_KEYWORD),
        Map.entry("bool", TokenType.BOOL_KEYWORD),
        Map.entry("str", TokenType.STRING_KEYWORD),
        Map.entry("struct", TokenType.STRUCT_KEYWORD)
    );

    protected Lexer(String sourceCode) {
        this.sourceCode = Objects.requireNonNull(sourceCode, "Source code cannot be null");
        this.codeLength = this.sourceCode.length();
    }

    protected void addToken(TokenType type, String literal) {
        tokens.add(new Token(type, literal, line));
    }

    protected void addLexError(ErrorType type, String message) {
        lexErrors.add(new LexError(type, message, line, current));
    }

    protected boolean isDone() {
        return current >= codeLength;
    }

    protected boolean isDone(int current) {
        return current >= codeLength;
    }

    protected char peek(int num) {
        if (isDone(current + num)) {
            return '\0';
        }

        return sourceCode.charAt(current + num);
    }

    protected char peek() {
        return peek(0);
    }

    protected boolean matchNext(char expected) {
        if (peek(1) != expected) {
            return false;
        }

        ++current;
        return true;
    }

    protected void countNewlines(int from, int to) {
        for (int i = from; i < to; ++i) {
            if (sourceCode.charAt(i) == '\n') {
                line++;
            }
        }
    }

    protected boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    protected void lexNumber() {
        int start = current;
        boolean isDouble = false;

        do {
            ++current;
        } while (isDigit(peek()));

        if (peek() == '.' && isDigit(peek(1))) {
            isDouble = true;
            ++current;
            do {
                ++current;
            } while (isDigit(peek()));
        }

        String value = sourceCode.substring(start, current);
        --current;

        if (isDouble) {
            // use Double.parseDouble(value) in Parser
            addToken(TokenType.DOUBLE, value);
        } else {
            // use Integer.parseInt(value) in Parser
            addToken(TokenType.INT, value);
        }
    }

    protected void lexString() {
        if (isDone(current + 1)) {
            return;
        }

        int idx = sourceCode.indexOf('\'', current + 1);
        if (idx == -1) {
            addLexError(ErrorType.UNTERMINATED_TOKEN, "Unterminated string");
            countNewlines(current, codeLength);
            current = codeLength - 1;
            return;
        }

        countNewlines(current, idx);
        String contents = sourceCode.substring(current + 1, idx);
        current = idx;
        addToken(TokenType.STRING, contents);
    }

    protected boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    protected boolean isAlnum(char c) {
        return isAlpha(c) || isDigit(c);
    }

    protected boolean isValidIdentifier(char c) {
        return isAlnum(c) || c == '_';
    }

    protected void lexIdentifier() {
        int start = current;
        do {
            ++current;
        } while (isValidIdentifier(peek()));

        String text = sourceCode.substring(start, current);
        --current;
        TokenType type = keywords.get(text);
        if (type == null) {
            type = TokenType.IDENTIFIER;
            addToken(type, text);
        } else {
            addToken(type, null);
        }
    }

    abstract LexList lex();
}
