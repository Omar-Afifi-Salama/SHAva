package com.framework.view;

import java.util.Objects;
import java.util.List;
import java.util.ArrayList;

abstract class Lexer {
    protected final String sourceCode;
    protected final int codeLength;

    protected final List<Token> tokens = new ArrayList<>();
    protected final ErrorList<LexError> errors = new ArrayList<>();
    protected int start = 0, current = 0, line = 1;

    protected Lexer(String sourceCode) {
        this.sourceCode = Objects.requireNonNull(sourceCode, "Source code cannot be null");
        this.codeLength = this.sourceCode.length();
    }

    protected void addToken(TokenType type, String literal) {
        String text = sourceCode.substring(start, current);
        tokens.add(new Token(type, literal, line));
    }

    protected char getCharAndAdvance() {
        return sourceCode.charAt(current++);
    }

    protected boolean done() {
        return current >= codeLength;
    }

    protected boolean done(int current) {
        return current >= codeLength;
    }

    protected boolean matchNext(char expected) {
        if (done() || sourceCode.charAt(current) != expected) {
            return false;
        }

        ++current;
        return true;
    }

    abstract LexList lex();
}
