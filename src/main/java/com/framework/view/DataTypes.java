package com.framework.view;

record Token() {}
record LexError() {}
record LexList(List<Token> Tokens, List<LexError> Errors) {}
