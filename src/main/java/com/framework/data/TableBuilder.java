package com.framework.data;

import java.util.ArrayList;
import java.util.List;

public class TableBuilder {

    private String primaryKeySql;
    private final List<Column> columns = new ArrayList<>();
    private final List<String> foreignKeys = new ArrayList<>();
    private final List<String> indexColumns = new ArrayList<>();

    public TableBuilder id(String name) {
        this.primaryKeySql = NamingUtils.toSnakeCase(name) + " INTEGER PRIMARY KEY AUTOINCREMENT";
        return this;
    }

    public TableBuilder id() {
        return id("id");
    }

    public Column integer(String name) {
        return addColumn(name, "INTEGER");
    }

    public Column longInteger(String name) {
        return addColumn(name, "BIGINT");
    }

    public Column string(String name) {
        return addColumn(name, "VARCHAR(255)");
    }

    public Column text(String name) {
        return addColumn(name, "TEXT");
    }

    public Column bool(String name) {
        return addColumn(name, "BOOLEAN");
    }

    public Column doubleNumber(String name) {
        return addColumn(name, "DOUBLE");
    }

    public Column timestamp(String name) {
        return addColumn(name, "TIMESTAMP");
    }

    public TableBuilder foreignKey(String columnName, String refTable, String refColumn) {
        String col = NamingUtils.toSnakeCase(columnName.trim());
        String refTableSnake = NamingUtils.toSnakeCase(refTable.trim());
        String refColumnSnake = NamingUtils.toSnakeCase(refColumn.trim());

        if (!NamingUtils.isSafeIdentifier(col)) {
            throw new DatabaseException("Invalid column name: " + columnName, null);
        }
        if (!NamingUtils.isSafeIdentifier(refTableSnake)) {
            throw new DatabaseException("Invalid reference table name: " + refTable, null);
        }
        if (!NamingUtils.isSafeIdentifier(refColumnSnake)) {
            throw new DatabaseException("Invalid reference column name: " + refColumn, null);
        }

        columns.add(new Column(col, "INTEGER"));

        foreignKeys.add(
            "FOREIGN KEY (%s) REFERENCES %s(%s)".formatted(col, refTableSnake, refColumnSnake)
        );

        return this;
    }

    public TableBuilder index(String column) {
        String snake = NamingUtils.toSnakeCase(column.trim());
        if (!NamingUtils.isSafeIdentifier(snake)) {
            throw new DatabaseException("Invalid index column name: " + column, null);
        }
        indexColumns.add(snake);
        return this;
    }

    String buildColumns() {
        if (columns.isEmpty() && primaryKeySql == null) {
            throw new DatabaseException("Table has no columns defined", null);
        }

        List<String> parts = new ArrayList<>();

        if (primaryKeySql != null) {
            parts.add(primaryKeySql);
        }

        for (Column column : columns) {
            parts.add(column.toSql());
        }

        parts.addAll(foreignKeys);

        return String.join(", ", parts);
    }

    List<String> indexColumns() {
        return indexColumns;
    }

    private Column addColumn(String name, String sqlType) {
        Column column = new Column(NamingUtils.toSnakeCase(name.trim()), sqlType);
        columns.add(column);
        return column;
    }
}
