package com.miniql.lexer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Lexer {
    private static final Pattern REGEX = Pattern.compile(
            "(?<KEYWORD>\\b(?:create|table|insert|into|values|select|from|where|delete|update|set|primary|key|quit|exit|and|or|int|varchar|char|date)\\b)"
                    + "|(?<IDENT>[A-Za-z_]\\w*)"
                    + "|(?<INT>\\d+)"
                    + "|(?<STRING>'[^']*')"
                    + "|(?<OP>[+\\-*/=<>!]=?)"
                    + "|(?<DELIM>[(),;])"
                    + "|(?<SKIP>\\s+|--[^\\n]*)",
            Pattern.CASE_INSENSITIVE | Pattern.COMMENTS
    );

    private final String src;
    private final List<TokenInstance> tokens = new ArrayList<>();
    private int line = 1, column = 1;

    public Lexer(String src) {
        this.src = src;
    }

    public List<TokenInstance> scan() {
        Matcher m = REGEX.matcher(src);
        while (m.find()) {
            if (m.group("SKIP") != null) {          // 空白 / 注释
                advance(m.group("SKIP"));
                continue;
            }
            TokenType type;
            String text = m.group();
            if (m.group("KEYWORD") != null) {
                try {
                    type = TokenType.valueOf(text.toUpperCase());
                } catch (IllegalArgumentException e) {
                    type = TokenType.ILLEGAL;
                }
            } else if (m.group("IDENT") != null) {
                type = TokenType.IDENTIFIER;
            } else if (m.group("INT") != null) {
                type = TokenType.INTEGER_LITERAL;
            } else if (m.group("STRING") != null) {
                type = TokenType.STRING_LITERAL;
            } else if (m.group("OP") != null) {
                type = switch (text) {
                    case "+" -> TokenType.PLUS;
                    case "-" -> TokenType.MINUS;
                    case "*" -> TokenType.STAR;
                    case "/" -> TokenType.DIVIDE;
                    case "=" -> TokenType.EQ;
                    case "!=" , "<>" -> TokenType.NE;
                    case "<"  -> TokenType.LT;
                    case ">"  -> TokenType.GT;
                    case "<=" -> TokenType.LE;
                    case ">=" -> TokenType.GE;
                    default -> TokenType.ILLEGAL;
                };
            } else if (m.group("DELIM") != null) {
                type = switch (text) {
                    case "(" -> TokenType.LPAREN;
                    case ")" -> TokenType.RPAREN;
                    case "," -> TokenType.COMMA;
                    case ";" -> TokenType.SEMICOLON;
                    default -> TokenType.ILLEGAL;
                };
            } else {
                type = TokenType.ILLEGAL;
            }
            tokens.add(new TokenInstance(type, text, line, column));
            advance(text);
        }
        tokens.add(new TokenInstance(TokenType.EOF, "", line, column));
        return tokens;
    }

    private void advance(String txt) {
        for (char c : txt.toCharArray()) {
            if (c == '\n') { line++; column = 1; }
            else           { column++; }
        }
    }
}