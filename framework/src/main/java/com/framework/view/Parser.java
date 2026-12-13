package com.framework.view;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;
import java.util.Map;

final class Parser {
    private final List<Token> tokens;
    private final int listSize;
    private int current = 0;

    Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.listSize = this.tokens.size();
    }

    private static final Map<String, Boolean> VoidTags = Map.ofEntries(
        Map.entry("area", true),
        Map.entry("base", true),
        Map.entry("br", true),
        Map.entry("col", true),
        Map.entry("embed", true),
        Map.entry("hr", true),
        Map.entry("img", true),
        Map.entry("input", true),
        Map.entry("link", true),
        Map.entry("meta", true),
        Map.entry("source", true),
        Map.entry("track", true),
        Map.entry("wbr", true)
    );

    private Token peek(int num) {
        return tokens.get(Math.max(0, Math.min(current + num, listSize - 1)));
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

    private Token peekAndAdvance() {
        Token token = peek();
        if (token.type() != TokenType.EOF) {
            ++current;
        }
        return token;
    }

    private boolean check(TokenType type) {
        return peek().type() == type;
    }

    private boolean matchAndAdvance(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                peekAndAdvance();
                return true;
            }
        }
        return false;
    }

    private RuntimeException error(Token token, String message) {
        return new RuntimeException("Line " + token.line() + ": " + message + ", found " + token.type()); // Line X: Expected Y, found Z
    }

    private RuntimeException error(String message) {
        return new RuntimeException("Line " + previous().line() + ": " + message + ", found " + peek().type());
    }

    private Token expectAndAdvance(TokenType type) {
        if (!check(type)) {
            throw error("Expected " + type);
        }

        return peekAndAdvance();
    }

    private <T> T expectSemicolonAndAdvance(T node) {
        expectAndAdvance(TokenType.SEMICOLON);
        return node;
    }

    private VarType type() {
        Token token = peekAndAdvance();
        return switch (token.type()) {
            case TokenType.STRING_KEYWORD -> VarType.STRING;
            case TokenType.INT_KEYWORD -> VarType.INT;
            case TokenType.DOUBLE_KEYWORD -> VarType.DOUBLE;
            case TokenType.BOOL_KEYWORD -> VarType.BOOL;
            case TokenType.VOID_KEYWORD -> VarType.VOID;
            default -> throw error(token, "Expected type");
        };
    }

    // void is only allowed as a return type
    private VarType valueType() {
        if (check(TokenType.VOID_KEYWORD)) {
            throw error(peek(), "Expected value type");
        }
        return type();
    }

    // Expressions from low to high priority, logical operators, then equality, comparisons, addition, multiplication, negation, exponentation, casting, and parentheses
    private Expr expression() {
        return quickOr();
    }

    private Expr quickOr() {
        return binary(this::quickAnd, TokenType.OR_OR);
    }

    private Expr quickAnd() {
        return binary(this::or, TokenType.AND_AND);
    }

    private Expr or() {
        return binary(this::and, TokenType.OR);
    }

    private Expr and() {
        return binary(this::not, TokenType.AND);
    }

    private Expr not() {
        if (matchAndAdvance(TokenType.NOT)) {
            return new Unary(previous().type(), not());
        }
        return equality();
    }

    private Expr equality() {
        return binary(this::comparison, TokenType.EQUAL_EQUAL, TokenType.NOT_EQUAL);
    }

    private Expr comparison() {
        return binary(this::term, TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL);
    }

    private Expr term() {
        return binary(this::factor, TokenType.PLUS, TokenType.MINUS);
    }

    private Expr factor() {
        return binary(this::unary, TokenType.STAR, TokenType.SLASH);
    }

    private Expr unary() {
        if (matchAndAdvance(TokenType.MINUS)) {
            return new Unary(previous().type(), unary());
        }
        return exponent();
    }

    private Expr exponent() {
        Expr base = casting();
        if (matchAndAdvance(TokenType.STAR_STAR)) {
            return new Binary(base, TokenType.STAR_STAR, unary());
        }
        return base;
    }

    private Expr casting() {
        Expr expr = primary();
        while (matchAndAdvance(TokenType.DOT)) {
            Token method = expectAndAdvance(TokenType.IDENTIFIER);
            VarType target = switch (method.lexeme()) {
                case "to_str" -> VarType.STRING;
                case "to_int" -> VarType.INT;
                case "to_double" -> VarType.DOUBLE;
                default -> throw error(method, "Unknown conversion");
            };
            expectAndAdvance(TokenType.LEFT_PAREN);
            expectAndAdvance(TokenType.RIGHT_PAREN);
            expr = new Cast(expr, target);
        }
        return expr;
    }

    private Expr parenthesized() {
        expectAndAdvance(TokenType.LEFT_PAREN);
        Expr expr = expression();
        expectAndAdvance(TokenType.RIGHT_PAREN);
        return expr;
    }

    private Expr primary() {
        if (check(TokenType.LEFT_PAREN)) {
            return parenthesized();
        }

        if (check(TokenType.IDENTIFIER) && next().type() == TokenType.LEFT_PAREN) {
            return call();
        }

        Token token = peekAndAdvance();
        return switch (token.type()) {
            case TokenType.INT -> {
                try {
                    yield new Literal(Integer.parseInt(token.lexeme()));
                } catch (NumberFormatException e) {
                    throw error(token, "Integer out of range");
                }
            }
            case TokenType.DOUBLE -> {
                double value = Double.parseDouble(token.lexeme());
                if (Double.isInfinite(value)) {
                    throw error(token, "Double out of range");
                }
                yield new Literal(value);
            }
            case TokenType.STRING -> new Literal(token.lexeme());
            case TokenType.TRUE -> new Literal(true);
            case TokenType.FALSE -> new Literal(false);
            case TokenType.IDENTIFIER -> new Variable(token.lexeme());
            default -> throw error(token, "Expected expression");
        };
    }

    private Expr binary(Supplier<Expr> suppliedExpr, TokenType... operators) {
        Expr expr = suppliedExpr.get();
        while (matchAndAdvance(operators)) {
            expr = new Binary(expr, previous().type(), suppliedExpr.get());
        }
        return expr;
    }

    // Statements
    private Stmt statement() {
        return switch (peek().type()) {
            case TokenType.STRING_KEYWORD, TokenType.INT_KEYWORD, TokenType.DOUBLE_KEYWORD, TokenType.BOOL_KEYWORD, TokenType.VOID_KEYWORD -> declaration(); // void is rejected by valueType()
            case TokenType.IDENTIFIER -> next().type() == TokenType.LEFT_PAREN ? expectSemicolonAndAdvance(call()) : expectSemicolonAndAdvance(assignment());
            case TokenType.HASHTAG -> tagStatement();
            case TokenType.LEFT_BRACE -> block();
            case TokenType.IF -> ifStatement();
            case TokenType.WHILE -> whileStatement();
            case TokenType.FOR -> forStatement();
            case TokenType.RETURN -> returnStatement();
            case TokenType.YIELD -> yieldStatement();
            default -> throw error(peek(), "Expected statement");
        };
    }

    private Declaration declaration() {
        VarType type = valueType(); // not void
        String name = expectAndAdvance(TokenType.IDENTIFIER).lexeme();
        expectAndAdvance(TokenType.EQUAL);
        return expectSemicolonAndAdvance(new Declaration(type, name, expression()));
    }

    private FunctionDeclaration function() {
        VarType returnType = type();
        expectAndAdvance(TokenType.FUNCTION);
        String name = expectAndAdvance(TokenType.IDENTIFIER).lexeme();

        expectAndAdvance(TokenType.LEFT_PAREN);
        List<Parameter> params = new ArrayList<>();
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                params.add(new Parameter(valueType(), expectAndAdvance(TokenType.IDENTIFIER).lexeme()));
            } while (matchAndAdvance(TokenType.COMMA));
        }
        expectAndAdvance(TokenType.RIGHT_PAREN);

        return new FunctionDeclaration(returnType, name, params, block());
    }

    private Assignment assignment() {
        String name = expectAndAdvance(TokenType.IDENTIFIER).lexeme();
        Variable variable = new Variable(name);
        Token operator = peekAndAdvance();

        Expr value = switch (operator.type()) {
            case TokenType.EQUAL -> expression();
            case TokenType.PLUS_EQUAL -> new Binary(variable, TokenType.PLUS, expression());
            case TokenType.MINUS_EQUAL -> new Binary(variable, TokenType.MINUS, expression());
            default -> throw error(operator, "Expected assignment");
        };
        return new Assignment(name, value);
    }

    private Block block() {
        expectAndAdvance(TokenType.LEFT_BRACE);
        List<Stmt> stmts = new ArrayList<>();
        while (!check(TokenType.RIGHT_BRACE) && !check(TokenType.EOF)) {
            stmts.add(statement());
        }
        expectAndAdvance(TokenType.RIGHT_BRACE);
        return new Block(stmts);
    }

    private If ifStatement() {
        // cannot start with elif or else, protected by statement()
        peekAndAdvance(); // if or elif
        Expr cond = parenthesized();
        Block thenBranch = block();

        Stmt elseBranch = null;
        if (check(TokenType.ELSE_IF)) {
            elseBranch = ifStatement();
        } else if (matchAndAdvance(TokenType.ELSE)) {
            elseBranch = block();
        }
        return new If(cond, thenBranch, elseBranch);
    }

    private While whileStatement() {
        expectAndAdvance(TokenType.WHILE);
        return new While(parenthesized(), block());
    }

    private Block forStatement() { // re-written as while
        expectAndAdvance(TokenType.FOR);
        expectAndAdvance(TokenType.LEFT_PAREN);
        Stmt init = check(TokenType.IDENTIFIER) ? expectSemicolonAndAdvance(assignment()) : declaration();
        Expr cond = expectSemicolonAndAdvance(expression());
        Assignment update = assignment();
        expectAndAdvance(TokenType.RIGHT_PAREN);

        Block body = new Block(List.of(block(), update));
        return new Block(List.of(init, new While(cond, body)));
    }

    private Return returnStatement() {
        expectAndAdvance(TokenType.RETURN);
        return expectSemicolonAndAdvance(new Return(check(TokenType.SEMICOLON) ? null : expression()));
    }

    private Yield yieldStatement() {
        expectAndAdvance(TokenType.YIELD);
        return expectSemicolonAndAdvance(new Yield(expression()));
    }

    private Stmt tagStatement() {
        expectAndAdvance(TokenType.HASHTAG);
        String name = expectAndAdvance(TokenType.IDENTIFIER).lexeme();

        expectAndAdvance(TokenType.LEFT_PAREN);
        List<TagAttribute> attributes = new ArrayList<>();
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                String attrName = expectAndAdvance(TokenType.IDENTIFIER).lexeme();
                expectAndAdvance(TokenType.COLON);
                Expr attrVal = expression();
                attributes.add(new TagAttribute(attrName, attrVal));
            } while (matchAndAdvance(TokenType.COMMA));
        }
        expectAndAdvance(TokenType.RIGHT_PAREN);

        Boolean isVoid = VoidTags.get(name);

        if (isVoid != null && isVoid) {
            expectSemicolonAndAdvance(null);
            return new VoidTag(name, attributes);
        }

        return new BlockTag(name, attributes, block());
    }

    // Function Call
    private Call call() {
        String name = expectAndAdvance(TokenType.IDENTIFIER).lexeme();

        expectAndAdvance(TokenType.LEFT_PAREN);
        List<Expr> args = new ArrayList<>();
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                args.add(expression());
            } while (matchAndAdvance(TokenType.COMMA));
        }
        expectAndAdvance(TokenType.RIGHT_PAREN);

        return new Call(name, args);
    }

    // Parse
    List<Stmt> parse() {
        List<Stmt> stmts = new ArrayList<>();
        while (!check(TokenType.EOF)) {
            boolean isFunction = (next().type() == TokenType.FUNCTION); // functions are only allowed at the top level
            stmts.add(isFunction ? function() : statement());
        }
        return stmts;
    }
}
