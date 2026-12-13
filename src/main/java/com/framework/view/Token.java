package com.framework.view;

import java.util.List;

enum TokenType {
    // Punctuation
    COMMA, DOT, COLON, SEMICOLON, EQUAL,
    LEFT_PAREN, RIGHT_PAREN,
    LEFT_BRACE, RIGHT_BRACE,
    LEFT_BRACKET, RIGHT_BRACKET,
    DOLLAR, HASHTAG,

    // Arithmetic Operators
    PLUS, PLUS_EQUAL,
    MINUS, MINUS_EQUAL,
    STAR, STAR_STAR,
    SLASH,

    // Logical Operators
    AND, OR, NOT, // never short-circuits
    AND_AND, OR_OR, // always short-circuits
    EQUAL_EQUAL, NOT_EQUAL,
    GREATER, GREATER_EQUAL,
    LESS, LESS_EQUAL,

    // Data Types
    IDENTIFIER, STRING_KEYWORD, INT_KEYWORD, DOUBLE_KEYWORD, BOOL_KEYWORD, VOID_KEYWORD,

    // Data Values
    STRING, INT, DOUBLE,
    TRUE, FALSE,

    // Keywords
    IF, ELSE_IF, ELSE,
    FOR, WHILE,
    RETURN, YIELD,
    FUNCTION,

    EOF

    // Comments discarded during lexing
    /*
    SLASH_SLASH,
    SLASH_STAR,
    STAR_SLASH,
    */
}

enum ErrorType {
    UNEXPECTED_TOKEN,
    MALFORMED_TOKEN,
    UNTERMINATED_TOKEN
}

enum VarType {
    STRING, INT, DOUBLE, BOOL, VOID
}

record Token(TokenType type, String lexeme, int line) {}
record LexError(ErrorType error, String errorMessage, int line, int col) {}
record LexList(List<Token> tokens, List<LexError> errors) {}
