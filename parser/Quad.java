package com.miniql.parser;

public record Quad(String op, String arg1, String arg2, String result) {
    @Override public String toString() {
        return "(" + op + ", " + arg1 + ", " + arg2 + ", " + result + ")";
    }
}