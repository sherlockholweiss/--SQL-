package com.miniql.parser;

import com.miniql.lexer.*;
public class ParserTest {
    public static void main(String[] args) {
        String sql = """
            CREATE TABLE users (id INT, name VARCHAR);
            INSERT INTO users VALUES (1, 'Alice');
            SELECT id, name FROM users WHERE id >= 1;
            """;
        var tokens = new Lexer(sql).scan();
        AST.Program prog = new Parser(tokens).parse();
        prog.stmts().forEach(System.out::println);
    }
}