package com.miniql.semantic;

public record SemanticError(String msg, int line, int column) {
    @Override
    public String toString() {
        return String.format("SemanticError[%d:%d] %s", line, column, msg);
    }
}