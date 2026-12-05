package com.framework.view;

import java.util.List;

record Token(TokenType type, String lexeme, int line) {}
record LexError() {}
record LexList(List<Token> Tokens, List<LexError> Errors) {}
