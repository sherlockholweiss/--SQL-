package com.miniql.parser;

import java.util.List;

public sealed interface AST {
    record Program(List<Statement> stmts) implements AST {}
    sealed interface Statement extends AST {}
    record SelectStatement(List<String> columns, String table, Expr where) implements Statement {}
    record InsertStatement(String table, List<String> columns, List<Expr> values) implements Statement {}
    record CreateStatement(String table, List<ColDef> cols) implements Statement {}
    record ColDef(String name, String dataType) implements AST {}
    record UpdateStatement(String table, List<Assign> assigns, Expr where) implements Statement {}
    record DeleteStatement(String table, Expr where) implements Statement {}
    record Assign(String column, Expr value) implements AST {}
    sealed interface Expr extends AST {}
    record BinaryExpr(Expr left, String op, Expr right) implements Expr {}
    record Identifier(String name) implements Expr {}
    record IntLiteral(int value) implements Expr {}
    record StringLiteral(String value) implements Expr {}
}