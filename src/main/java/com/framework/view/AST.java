package com.framework.view;

import java.util.List;

// Expressions
sealed interface Expr permits Literal, Variable, Unary, Binary, Cast, Call {}

record Literal(Object val) implements Expr {}
record Variable(String name) implements Expr {}
record Unary(TokenType operation, Expr right) implements Expr {}
record Binary(Expr left, TokenType operation, Expr right) implements Expr {}
record Cast(Expr val, VarType target) implements Expr {}

// Statements
sealed interface Stmt permits Declaration, FunctionDeclaration, Assignment, Block, If, While, Return, Yield, VoidTag, BlockTag, Call {}

record Declaration(VarType type, String name, Expr val) implements Stmt {}
record FunctionDeclaration(VarType returnType, String name, List<Parameter> parameters, Block body) implements Stmt {}
record Assignment(String name, Expr val) implements Stmt {}
record Block(List<Stmt> stmts) implements Stmt {}
record If(Expr cond, Stmt thenBranch, Stmt elseBranch) implements Stmt {}
record While(Expr cond, Stmt body) implements Stmt {}
record Return(Expr val) implements Stmt {}
record Yield(Expr val) implements Stmt {}
record VoidTag(String name, List<TagAttribute> attributes) implements Stmt {}
record BlockTag(String name, List<TagAttribute> attributes, Block body) implements Stmt {}

// Neither
record Parameter(VarType type, String name) {}
record TagAttribute(String name, Expr val) {}

// Both
record Call(String name, List<Expr> args) implements Expr, Stmt {}
