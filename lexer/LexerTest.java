package com.miniql.lexer;

public class LexerTest {
    public static void main(String[] args) {
        String sql = """
            -- 示例 SQL
            SELECT id, name
            FROM   user
            WHERE  age >= 18 AND name != 'root';
            """;
        new Lexer(sql).scan().forEach(System.out::println);
    }
}