package com.miniql.semantic;
import java.util.stream.Collectors;
import java.util.*;

public final class SymbolTable {
    // Table name -> TableMeta
    public final Map<String, TableMeta> tables = new HashMap<>();

    public void createTable(String table, List<ColumnMeta> cols) {
        tables.put(table, new TableMeta(cols));
    }

    public TableMeta getTable(String table) {
        return tables.get(table);
    }

    /* ---- Metadata ---- */
    public static final class TableMeta {
        public final List<ColumnMeta> columns;
        public final Map<String, ColumnMeta> colMap;
        public final Map<String, Integer> colIndexMap;

        TableMeta(List<ColumnMeta> cols) {
            this.columns = List.copyOf(cols);
            this.colMap = cols.stream().collect(Collectors.toMap(c -> c.name, c -> c));
            this.colIndexMap = new HashMap<>();
            for (int i = 0; i < cols.size(); i++) {
                colIndexMap.put(cols.get(i).name, i);
            }
        }
    }

    public static final class ColumnMeta {
        public final String name;
        public final String dataType;

        public ColumnMeta(String name, String dataType) {
            this.name = name;
            this.dataType = dataType;
        }
    }
}