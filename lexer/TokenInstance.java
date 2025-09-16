package com.miniql.lexer;

public record TokenInstance(TokenType type, String text, int line, int column) {
    @Override
    public String toString() {
        return String.format("[%s, '%s', %d, %d]", type.name(), text, line, column);
    }
}