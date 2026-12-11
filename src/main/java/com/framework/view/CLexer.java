package com.framework.view;

import java.util.List;
import java.util.ArrayList;

public final class CLexer extends Lexer {
    public CLexer(String sourceCode) {
        super(sourceCode);
    }

    private void scan() {
        char c = getCharAndAdvance();
        switch (c) {
            // Whitespace
            case ' ', '\r' , '\t' -> {}
            case '\n' -> ++line;

            // Punctuation
            case ',' -> addToken(TokenType.COMMA, null);
            case '.' -> addToken(TokenType.DOT, null);
            case ':' -> addToken(TokenType.COLON, null);
            case ';' -> addToken(TokenType.SEMICOLON, null);
            case '=' -> addToken(matchNext('=') ? TokenType.EQUAL_EQUAL : TokenType.EQUAL, null); // assignment vs equality
            case '(' -> addToken(TokenType.LEFT_PAREN, null);
            case ')' -> addToken(TokenType.RIGHT_PAREN, null);
            case '{' -> addToken(TokenType.LEFT_BRACE, null);
            case '}' -> addToken(TokenType.RIGHT_BRACE, null);
            case '[' -> addToken(TokenType.LEFT_BRACKET, null);
            case ']' -> addToken(TokenType.RIGHT_BRACKET, null);
            case '$' -> addToken(TokenType.DOLLAR, null);
            case '#' -> addToken(TokenType.HASHTAG, null);

            // Arithmetic Operators
            case '+' -> addToken(matchNext('=') ? TokenType.PLUS_EQUAL : TokenType.PLUS, null);
            case '-' -> addToken(matchNext('=') ? TokenType.MINUS_EQUAL : TokenType.MINUS, null);
            case '*' -> {
                if (matchNext('/')) {
                    // raise error: this should be handled by /*
                } else if (matchNext('*')) {
                    addToken(TokenType.STAR_STAR, null);
                } else {
                    addToken(TokenType.STAR, null);
                }
            }
            case '/' -> {
                if (matchNext('/')) {
                    // comment: skip rest of line
                    int idx = sourceCode.indexOf('\n', current);
                    current = (idx == -1) ? codeLength : idx;
                } else if (matchNext('*')) {
                    // comment block
                    // todo: skip block
                } else {
                    addToken(TokenType.SLASH, null);
                }
            }

            // Logical Operators
            case '&' -> addToken(matchNext('&') ? TokenType.AND_AND : TokenType.AND, null);
            case '|' -> addToken(matchNext('|') ? TokenType.OR_OR : TokenType.OR, null);
            case '!' -> addToken(matchNext('=') ? TokenType.NOT_EQUAL : TokenType.NOT, null);
            case '>' -> addToken(matchNext('=') ? TokenType.GREATER_EQUAL : TokenType.GREATER, null);
            case '<' -> addToken(matchNext('=') ? TokenType.LESSER_EQUAL : TokenType.LESSER, null);
        }
    }

    @Override
    public LexList lex() {
        while (current < codeLength) {
            start = current;
            scan();
        }

        tokens.add(new Token(TokenType.EOF, null, line)); // Insert EOF Token for parser
        return new LexList(tokens, errors);
    }
}
