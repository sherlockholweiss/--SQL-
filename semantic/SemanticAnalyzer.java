package com.miniql.semantic;

import com.miniql.parser.AST;
import java.util.*;

public final class SemanticAnalyzer {
    private final SymbolTable symTab;
    private final List<SemanticError> errors = new ArrayList<>();

    public SemanticAnalyzer(SymbolTable symTab) {
        this.symTab = symTab;
    }

    public List<SemanticError> analyze(AST.Statement stmt) {
        analyzeStmt(stmt);
        return errors;
    }

    /* ---------- 语句 ---------- */
    public void analyzeStmt(AST.Statement stmt) {
        if (stmt instanceof AST.SelectStatement s) {
            analyzeSelect(s);
        } else if (stmt instanceof AST.InsertStatement s) {
            analyzeInsert(s);
        } else if (stmt instanceof AST.CreateStatement s) {
            analyzeCreate(s);
        } else if (stmt instanceof AST.UpdateStatement s) {
            analyzeUpdate(s);
        } else if (stmt instanceof AST.DeleteStatement s) {
            analyzeDelete(s);
        }
    }

    public void analyzeUpdate(AST.UpdateStatement u) {
        var table = symTab.getTable(u.table());
        if (table == null) {
            errors.add(new SemanticError("table " + u.table() + " does not exist", 0, 0));
            return;
        }
        for (AST.Assign assign : u.assigns()) {
            if (!table.colMap.containsKey(assign.column())) {
                errors.add(new SemanticError("unknown column " + assign.column(), 0, 0));
            }
            analyzeExpr(assign.value(), table);
        }
        if (u.where() != null) {
            analyzeExpr(u.where(), table);
        }
    }

    public void analyzeDelete(AST.DeleteStatement d) {
        var table = symTab.getTable(d.table());
        if (table == null) {
            errors.add(new SemanticError("table " + d.table() + " does not exist", 0, 0));
            return;
        }
        if (d.where() != null) {
            analyzeExpr(d.where(), table);
        }
    }

    public void analyzeCreate(AST.CreateStatement c) {
        if (symTab.getTable(c.table()) != null) {
            errors.add(new SemanticError("table " + c.table() + " already exists", 0, 0));
            return;
        }
        List<SymbolTable.ColumnMeta> cols = new ArrayList<>();
        for (AST.ColDef def : c.cols()) {
            cols.add(new SymbolTable.ColumnMeta(def.name(), def.dataType()));
        }
        symTab.createTable(c.table(), cols);
    }

    public void analyzeInsert(AST.InsertStatement i) {
        var table = symTab.getTable(i.table());
        if (table == null) {
            errors.add(new SemanticError("table " + i.table() + " does not exist", 0, 0));
            return;
        }
        // If column names are provided, their count must match the values count.
        if (i.columns() != null && i.columns().size() != i.values().size()) {
            errors.add(new SemanticError("column count does not match value count", 0, 0));
            return;
        }
        // If column names are NOT provided, the values count must match the table's total column count.
        if (i.columns() == null && i.values().size() != table.columns.size()) {
            errors.add(new SemanticError("column count does not match value count for table", 0, 0));
            return;
        }
        if (i.columns() != null) {
            for (String c : i.columns()) {
                if (!table.colMap.containsKey(c))
                    errors.add(new SemanticError("unknown column " + c, 0, 0));
            }
        }
        for (AST.Expr v : i.values()) analyzeExpr(v, table);
    }

    public void analyzeSelect(AST.SelectStatement s) {
        var table = symTab.getTable(s.table());
        if (table == null) {
            errors.add(new SemanticError("table " + s.table() + " does not exist", 0, 0));
            return;
        }
        for (String c : s.columns()) {
            if (c.equals("*")) continue;
            if (!table.colMap.containsKey(c))
                errors.add(new SemanticError("unknown column " + c, 0, 0));
        }
        if (s.where() != null) analyzeExpr(s.where(), table);
    }

    /* ---------- 表达式 ---------- */
    public void analyzeExpr(AST.Expr expr, SymbolTable.TableMeta table) {
        if (expr instanceof AST.BinaryExpr b) {
            analyzeExpr(b.left(), table);
            analyzeExpr(b.right(), table);
        } else if (expr instanceof AST.Identifier id) {
            if (!table.colMap.containsKey(id.name())) {
                errors.add(new SemanticError("unknown column " + id.name(), 0, 0));
            }
        }
    }
}