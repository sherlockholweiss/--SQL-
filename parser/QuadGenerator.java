package com.miniql.parser;

import java.util.*;

public final class QuadGenerator {
    private final List<Quad> quads = new ArrayList<>();
    private int tempCount = 0;          // 临时变量计数器

    /* ========== 对外入口 ========== */
    public List<Quad> generate(AST.Program prog) {
        for (AST.Statement stmt : prog.stmts()) {
            genStatement(stmt);
        }
        return quads;
    }

    /* ---------- 语句 ---------- */
  private void genStatement(AST.Statement stmt) {
    if (stmt instanceof AST.SelectStatement s) {
        genSelect(s);
    } else if (stmt instanceof AST.InsertStatement s) {
        genInsert(s);
    } else if (stmt instanceof AST.CreateStatement s) {
        genCreate(s);
    }
}
    private void genSelect(AST.SelectStatement s) {
        // SELECT 列列表
        for (String col : s.columns()) {
            quads.add(new Quad("SELECT", col, "", s.table()));
        }
        // WHERE 表达式
        if (s.where() != null) {
            String t = genExpr(s.where());
            quads.add(new Quad("WHERE", t, "", ""));
        }
    }

    private void genInsert(AST.InsertStatement s) {
        List<String> valTmps = new ArrayList<>();
        for (AST.Expr v : s.values()) {
            valTmps.add(genExpr(v));
        }
        // 列列表可空
        String cols = s.columns() == null ? "*" : String.join(",", s.columns());
        quads.add(new Quad("INSERT", s.table(), cols, String.join("|", valTmps)));
    }

    private void genCreate(AST.CreateStatement s) {
        for (AST.ColDef def : s.cols()) {
            quads.add(new Quad("CREATECOL", s.table(), def.name(), def.dataType()));
        }
    }

    /* ---------- 表达式 ---------- */
  private String genExpr(AST.Expr expr) {
    if (expr instanceof AST.BinaryExpr b) {
        String left  = genExpr(b.left());
        String right = genExpr(b.right());
        String tmp   = newTemp();
        quads.add(new Quad(b.op(), left, right, tmp));
        return tmp;
    } else if (expr instanceof AST.Identifier i) {
        return i.name();
    } else if (expr instanceof AST.IntLiteral v) {
        return String.valueOf(v.value());
    } else if (expr instanceof AST.StringLiteral s) {
        return s.value();
    }
    return null;
}
    /* ---------- 工具 ---------- */
    private String newTemp() {
        return "_t" + (tempCount++);
    }
}