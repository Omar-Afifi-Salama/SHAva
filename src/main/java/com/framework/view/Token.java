package com.framework.view;

import java.util.List;

enum TokenType {
    // Data
    IDENTIFIER, STRING, INT, DOUBLE,

    // Keywords
    IF, ELSE, FOR, IN,

    // Punctuation
    COLON, COMMA, DOT,
    LEFT_PAREN, RIGHT_PAREN,
    DOLLAR_BRACE,   // ${
    RIGHT_BRACE,

    // Structure
    NEWLINE, INDENT, DEDENT,
    FRONT_MATTER,   // raw text between --- lines

    EOF
}

record Token(TokenType type, String literal, int line, int col) {}
record LexError(int line, int col, String message) {}
record LexList(List<Token> tokens) {}
