package com.miniql.parser;

import com.miniql.lexer.*;
import static com.miniql.lexer.TokenType.*;
import java.util.*;

public final class Parser {
    private final List<TokenInstance> tokens;
    private int pos = 0;

    public Parser(List<TokenInstance> tokens) {
        this.tokens = tokens;
    }

    public AST.Program parse() {
        List<AST.Statement> stmts = new ArrayList<>();
        while (peek().type() != TokenType.EOF) {
            stmts.add(statement());
        }
        return new AST.Program(stmts);
    }

    /* -------------------- Statements -------------------- */
    public AST.Statement statement() {
        return switch (peek().type()) {
            case SELECT -> selectStmt();
            case INSERT -> insertStmt();
            case CREATE -> createStmt();
            case UPDATE -> updateStmt();
            case DELETE -> deleteStmt();
            default -> throw error("unexpected statement");
        };
    }

    private AST.UpdateStatement updateStmt() {
        consume(TokenType.UPDATE);
        String table = consume(TokenType.IDENTIFIER).text();
        consume(TokenType.SET);
        List<AST.Assign> assigns = new ArrayList<>();
        assigns.add(assign());
        while (match(TokenType.COMMA)) assigns.add(assign());
        AST.Expr where = null;
        if (match(TokenType.WHERE)) where = orExpr();
        consume(TokenType.SEMICOLON);
        return new AST.UpdateStatement(table, assigns, where);
    }

    private AST.DeleteStatement deleteStmt() {
        consume(TokenType.DELETE);
        consume(TokenType.FROM);
        String table = consume(TokenType.IDENTIFIER).text();
        AST.Expr where = null;
        if (match(TokenType.WHERE)) where = orExpr();
        consume(TokenType.SEMICOLON);
        return new AST.DeleteStatement(table, where);
    }

    private AST.Assign assign() {
        String col = consume(TokenType.IDENTIFIER).text();
        consume(TokenType.EQ);
        AST.Expr val = expr();
        return new AST.Assign(col, val);
    }

    private AST.SelectStatement selectStmt() {
        consume(TokenType.SELECT);
        var cols = columnList();
        consume(TokenType.FROM);
        String table = consume(TokenType.IDENTIFIER).text();
        AST.Expr where = null;
        if (match(TokenType.WHERE)) where = orExpr();
        consume(TokenType.SEMICOLON);
        return new AST.SelectStatement(cols, table, where);
    }

    private AST.InsertStatement insertStmt() {
        consume(TokenType.INSERT); consume(TokenType.INTO);
        String table = consume(TokenType.IDENTIFIER).text();
        List<String> colNames = null;
        if (match(TokenType.LPAREN)) {
            colNames = columnList();
            consume(TokenType.RPAREN);
        }
        consume(TokenType.VALUES); consume(TokenType.LPAREN);
        var vals = valueList();
        consume(TokenType.RPAREN); consume(TokenType.SEMICOLON);
        return new AST.InsertStatement(table, colNames, vals);
    }

    private AST.CreateStatement createStmt() {
        consume(TokenType.CREATE); consume(TokenType.TABLE);
        String table = consume(TokenType.IDENTIFIER).text();
        consume(TokenType.LPAREN);
        var defs = colDefList();
        consume(TokenType.RPAREN); consume(TokenType.SEMICOLON);
        return new AST.CreateStatement(table, defs);
    }

    /* -------------------- Sub-procedures -------------------- */
    private List<String> columnList() {
        if (peek().type() == TokenType.STAR) {
            consume(TokenType.STAR);
            return List.of("*");
        }
        List<String> c = new ArrayList<>();
        c.add(consume(TokenType.IDENTIFIER).text());
        while (match(TokenType.COMMA)) c.add(consume(TokenType.IDENTIFIER).text());
        return c;
    }

    private List<AST.Expr> valueList() {
        List<AST.Expr> v = new ArrayList<>();
        v.add(expr());
        while (match(TokenType.COMMA)) v.add(expr());
        return v;
    }

    private List<AST.ColDef> colDefList() {
        List<AST.ColDef> d = new ArrayList<>();
        d.add(colDef());
        while (match(TokenType.COMMA)) d.add(colDef());
        return d;
    }

    private AST.ColDef colDef() {
        String name = consume(TokenType.IDENTIFIER).text();
        String dt = consume(TokenType.INT, TokenType.VARCHAR, TokenType.CHAR, TokenType.DATE).text();
        if (peek(TokenType.LPAREN) != null) {
            advance();
            String size = consume(TokenType.INTEGER_LITERAL).text();
            consume(TokenType.RPAREN);
            dt = dt + "(" + size + ")";
        }
        if (peek(TokenType.PRIMARY) != null) {
            consume(TokenType.PRIMARY);
            consume(TokenType.KEY);
            dt = dt + " PRIMARY KEY";
        }
        return new AST.ColDef(name, dt);
    }

    /* -------------------- Expressions -------------------- */
    private AST.Expr expr() { return orExpr(); }

    private AST.Expr orExpr() {
        AST.Expr left = andExpr();
        while (match(TokenType.OR)) {
            String op = prev().text();
            left = new AST.BinaryExpr(left, op, andExpr());
        }
        return left;
    }

    private AST.Expr andExpr() {
        AST.Expr left = cmpExpr();
        while (match(TokenType.AND)) {
            String op = prev().text();
            left = new AST.BinaryExpr(left, op, cmpExpr());
        }
        return left;
    }

    private AST.Expr cmpExpr() {
        AST.Expr left = addExpr();
        if (peek(TokenType.EQ, TokenType.NE, TokenType.LT, TokenType.GT, TokenType.LE, TokenType.GE) != null) {
            String op = advance().text();
            left = new AST.BinaryExpr(left, op, addExpr());
        }
        return left;
    }

    private AST.Expr addExpr() {
        AST.Expr left = mulExpr();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            String op = prev().text();
            left = new AST.BinaryExpr(left, op, mulExpr());
        }
        return left;
    }

    private AST.Expr mulExpr() {
        AST.Expr left = primary();
        while (match(TokenType.TIMES, TokenType.DIVIDE)) {
            String op = prev().text();
            left = new AST.BinaryExpr(left, op, primary());
        }
        return left;
    }

    private AST.Expr primary() {
        return switch (peek().type()) {
            case INTEGER_LITERAL -> new AST.IntLiteral(Integer.parseInt(advance().text()));
            case STRING_LITERAL  -> new AST.StringLiteral(advance().text());
            case IDENTIFIER      -> new AST.Identifier(advance().text());
            case LPAREN          -> { advance(); AST.Expr e = expr(); consume(TokenType.RPAREN); yield e; }
            default -> throw error("unexpected primary expression");
        };
    }

    /* -------------------- LL(1) Utility -------------------- */
    private TokenInstance peek(TokenType... types) {
        TokenInstance t = peek();
        for (TokenType tp : types) if (t.type() == tp) return t;
        return null;
    }

    private TokenInstance peek() {
        if (pos < tokens.size()) {
            return tokens.get(pos);
        }
        return tokens.get(tokens.size() - 1);
    }

    private TokenInstance advance() { return tokens.get(pos++); }
    private TokenInstance prev() { return tokens.get(pos - 1); }
    private boolean match(TokenType... types) {
        TokenInstance t = peek(types);
        if (t != null) {
            pos++;
            return true;
        }
        return false;
    }

    private TokenInstance consume(TokenType... types) {
        TokenInstance t = peek(types);
        if (t == null) throw error("expected " + Arrays.toString(types));
        pos++;
        return t;
    }

    private IllegalArgumentException error(String msg) {
        TokenInstance t = peek();
        return new IllegalArgumentException(
                msg + " at (" + t.line() + "," + t.column() + "), got " + t.text());
    }
}