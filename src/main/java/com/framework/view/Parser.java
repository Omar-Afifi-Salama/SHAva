package com.framework.view;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

final class Parser {
    private final List<Token> tokens;
    private final int listSize;
    private int current = 0;

    Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.listSize = this.tokens.size();
    }

    private Token peek(int num) {
        return tokens.get(Math.min(current + num, listSize - 1));
    }

    private Token peek() {
        return peek(0);
    }

    private Token next() {
        return peek(1);
    }

    private Token previous() {
        return peek(-1);
    }

    private Token advance() {
        Token token = peek();
        if (token.type() != TokenType.EOF) {
            ++current;
        }
        return token;
    }

    private boolean check(TokenType type) {
        return peek().type() == type;
    }

    // Statements
    /*
    private Stmt statement() {}
    private Declaration declaration() {}
    private FunctionDeclaration function() {}
    private Assignment assignment() {}
    private Block block() {}
    private If ifStatement() {}
    private While whileStatement() {}
    private Block forStatement() {} // re-written as while
    private Return returnStatement() {}
    */

    // Expressions from low to high priority
    /*
    private Expr expression() {}
    private Expr or() {}
    private Expr and() {}
    private Expr shortOr() {}
    private Expr shortAnd() {}
    private Expr equals() {}
    private Expr comparison() {}
    private Expr term() {}
    private Expr factor() {}
    private Expr binary() {}
    private Expr unary() {}
    private Expr exponent() {}
    private Expr casting() {}
    */

    /*
    List<Stmt> parse() {
        List<Stmt> stmts = new ArrayList<>();
        while (!check(TokenType.EOF)) {
            boolean isFunction = (peek(1).type() == TokenType.FUNCTION); // functions are only allowed at the top level
            stmts.add(isFunction ? function() : statement());
        }
        return stmts;
    }
    */
}
