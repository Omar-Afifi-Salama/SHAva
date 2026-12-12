package com.framework.view;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;

final class CLexer extends Lexer {
    CLexer(String sourceCode) {
        super(sourceCode);
    }

    private void scan() {
        char c = sourceCode.charAt(current);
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
//            case '$' -> addToken(TokenType.DOLLAR, null);
            case '#' -> addToken(TokenType.HASHTAG, null);

            // Arithmetic Operators
            case '+' -> addToken(matchNext('=') ? TokenType.PLUS_EQUAL : TokenType.PLUS, null);
            case '-' -> addToken(matchNext('=') ? TokenType.MINUS_EQUAL : TokenType.MINUS, null);
            case '*' -> {
                if (matchNext('*')) {
                    addToken(TokenType.STAR_STAR, null);
                    /*
                } else if (matchNext('/')) {
                    // comment block
                    // todo: skip block
                    // raise error as it should have been already handled
                */
                } else {
                    addToken(TokenType.STAR, null);
                }
            }
            case '/' -> {
                if (matchNext('/')) {
                    // comment: skip rest of line
                    int idx = sourceCode.indexOf('\n', current);
                    current = (idx == -1) ? codeLength - 1: idx - 1;
                    /*
                } else if (matchNext('*')) {
                    // comment block
                    // todo: skip block
                    */
                } else {
                    addToken(TokenType.SLASH, null);
                }
            }

            // Logical Operators
            case '&' -> addToken(matchNext('&') ? TokenType.AND_AND : TokenType.AND, null);
            case '|' -> addToken(matchNext('|') ? TokenType.OR_OR : TokenType.OR, null);
            case '!' -> addToken(matchNext('=') ? TokenType.NOT_EQUAL : TokenType.NOT, null);
            case '>' -> addToken(matchNext('=') ? TokenType.GREATER_EQUAL : TokenType.GREATER, null);
            case '<' -> addToken(matchNext('=') ? TokenType.LESS_EQUAL : TokenType.LESS, null);
            case '\\' -> {
                char nextChar = next();
                ++current;
                switch (nextChar) {
                    case '\\' -> addToken(TokenType.STRING, "\\");
                    case '\'' -> addToken(TokenType.STRING, "'");
                    case '\"' -> addToken(TokenType.STRING, "\"");
                    case 'n' -> addToken(TokenType.STRING, "\n");
                    default -> {
                        addLexError(ErrorType.UNEXPECTED_TOKEN, "Unexpected token " + nextChar);
                    }
                }
            }

            // String
            case '\'' -> lexString();
            // case '"' -> {} // todo: implement formatted strings

            // Handle numeric values
            case '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> {
                lexNumber();
            }

            default -> {
                // Handle keywords
                char currentChar = peek();
                if (isValidIdentifier(currentChar)) {
                    lexIdentifier();
                } else {
                    addLexError(ErrorType.UNEXPECTED_TOKEN, "Unexpected token " + currentChar);
                }
            }
        }
    }

    @Override
    LexList lex() {
        while (current < codeLength ) {
            scan();
            ++current;
        }

        addToken(TokenType.EOF, null); // Insert EOF Token for parser
        return new LexList(tokens, lexErrors);
    }
}
