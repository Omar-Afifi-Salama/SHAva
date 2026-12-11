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
    AND, OR, NOT, // never short circuits
    AND_AND, OR_OR, // always short circuits
    EQUAL_EQUAL, NOT_EQUAL,
    GREATER, GREATER_EQUAL,
    LESSER, LESSER_EQUAL,

    // Data Types
    IDENTIFIER, STRING_KEYWORD, BOOL_KEYWORD, INT_KEYWORD, DOUBLE_KEYWORD, STRUCT_KEYWORD,

    // Data Values
    STRING, BOOL, INT, DOUBLE, STRUCT,

    // Keywords
    TRUE, FALSE,
    IF, ELSE_IF, ELSE,
    FOR, WHILE,
    MUTABLE,
    IN,
    RETURN,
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

record Token(TokenType type, String literal, int line) {}
record LexError(ErrorType error, String errorMessage, int line, int col) {}
record LexList(List<Token> tokens, List<LexError> errors) {}
