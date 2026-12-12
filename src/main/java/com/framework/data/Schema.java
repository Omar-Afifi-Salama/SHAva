package com.framework.data;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Fluent CREATE TABLE builder: define tables in Java, no SQL migration files.
 * Column and TableBuilder live here because they are only ever used together.
 */
public class Schema {

    private final Database db;

    public Schema(Database db) {
        this.db = db;
    }

    public void createTable(String tableName, Consumer<TableBuilder> definition) {
        executeCreate(tableName, definition, false);
    }

    public void createTableIfNotExists(String tableName, Consumer<TableBuilder> definition) {
        executeCreate(tableName, definition, true);
    }

    public void dropTable(String tableName) {
        db.execute("DROP TABLE " + safe(tableName, "table name"));
    }

    public void dropTableIfExists(String tableName) {
        db.execute("DROP TABLE IF EXISTS " + safe(tableName, "table name"));
    }

    private void executeCreate(
        String tableName,
        Consumer<TableBuilder> definition,
        boolean ifNotExists
    ) {
        TableBuilder table = new TableBuilder();
        definition.accept(table);

        String ifNotExistsSql = ifNotExists ? "IF NOT EXISTS " : "";
        String sql = "CREATE TABLE %s%s (%s)".formatted(
            ifNotExistsSql,
            safe(tableName, "table name"),
            table.buildColumns()
        );

        db.execute(sql);

        // one statement per index
        for (String column : table.indexColumns()) {
            db.execute(
                "CREATE INDEX IF NOT EXISTS %s_%s_idx ON %s (%s)".formatted(
                    safe(tableName, "table name"),
                    column,
                    safe(tableName, "table name"),
                    column
                )
            );
        }
    }

    /** Validates and snake-cases a user-provided identifier. */
    private static String safe(String name, String what) {
        String snake = NamingUtils.toSnakeCase(name.trim());

        if (!NamingUtils.isSafeIdentifier(snake)) {
            throw new DatabaseException("Invalid " + what + ": " + name, null);
        }

        return snake;
    }

    /**
     * One column definition; modifiers chain: t.string("title").notNull().unique().
     */
    public record Column(String name, String sqlType, boolean required, boolean uniqueKey, Object defaultValue) {

        public Column {
            if (!NamingUtils.isSafeIdentifier(name)) {
                throw new DatabaseException("Invalid column name: " + name, null);
            }
        }

        Column(String name, String sqlType) {
            this(name, sqlType, false, false, null);
        }

        public Column notNull() {
            return new Column(name, sqlType, true, uniqueKey, defaultValue);
        }

        public Column unique() {
            return new Column(name, sqlType, required, true, defaultValue);
        }

        public Column defaultValue(Object value) {
            return new Column(name, sqlType, required, uniqueKey, value);
        }

        String toSql() {
            StringBuilder sql = new StringBuilder(name).append(" ").append(sqlType);

            if (defaultValue != null) {
                sql.append(" DEFAULT ").append(formatValue(defaultValue));
            }

            if (uniqueKey) {
                sql.append(" UNIQUE");
            }

            if (required) {
                sql.append(" NOT NULL");
            }

            return sql.toString();
        }

        private String formatValue(Object value) {
            if (value instanceof String s) {
                return "'" + s.replace("'", "''") + "'";
            }

            if (value instanceof Boolean b) {
                return b ? "1" : "0";
            }

            return String.valueOf(value);
        }
    }

    /**
     * Collects the column definitions for one table (the `t` in the lambda).
     */
    public static class TableBuilder {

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
            String col = safe(columnName, "column name");
            String refTableSnake = safe(refTable, "reference table name");
            String refColumnSnake = safe(refColumn, "reference column name");

            columns.add(new Column(col, "INTEGER"));

            foreignKeys.add(
                "FOREIGN KEY (%s) REFERENCES %s(%s)".formatted(col, refTableSnake, refColumnSnake)
            );

            return this;
        }

        public TableBuilder index(String column) {
            indexColumns.add(safe(column, "index column name"));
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
            Column column = new Column(safe(name, "column name"), sqlType);
            columns.add(column);
            return column;
        }
    }
}
