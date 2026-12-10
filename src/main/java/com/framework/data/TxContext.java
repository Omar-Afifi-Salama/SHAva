package com.framework.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class TxContext {

    private final Connection connection;

    TxContext(Connection connection) {
        this.connection = connection;

        try {
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to begin transaction", e);
        }
    }

    public int execute(String sql, Object... params) {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParams(stmt, params);
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to execute: " + sql, e);
        }
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParams(stmt, params);

            try (ResultSet rs = stmt.executeQuery()) {
                List<T> results = new ArrayList<>();

                while (rs.next()) {
                    results.add(mapper.map(rs));
                }

                return results;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query: " + sql, e);
        }
    }

    public <T> void insertAll(List<T> entities) {
        if (entities.isEmpty()) return;

        // Per-row inserts rather than one multi-row INSERT: the SQLite driver's
        // getGeneratedKeys() returns only the LAST row's rowid for multi-row
        // statements (verified by probe), so per-row inserts are the only way to
        // write back correct ids. Atomicity still holds — every insert runs on
        // this transaction's connection.
        EntityMeta meta = EntityMeta.of(entities.get(0).getClass());
        for (T entity : entities) {
            insertOne(entity, meta);
        }
    }

    private <T> void insertOne(T entity, EntityMeta meta) {
        List<EntityMeta.ColumnField> fields = meta.regularFields();

        StringBuilder cols = new StringBuilder();
        StringBuilder placeholders = new StringBuilder();
        List<Object> params = new ArrayList<>();

        for (int i = 0; i < fields.size(); i++) {
            EntityMeta.ColumnField col = fields.get(i);
            if (i > 0) {
                cols.append(", ");
                placeholders.append(", ");
            }
            cols.append(col.columnName());
            placeholders.append("?");
            params.add(meta.getFieldValue(col, entity));
        }

        String sql = "INSERT INTO %s (%s) VALUES (%s)".formatted(meta.tableName(), cols, placeholders);

        try (
            PreparedStatement stmt = connection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS
            )
        ) {
            bindParams(stmt, params.toArray());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DatabaseException("insertOne: no generated key returned", null);
                }

                long key = keys.getLong(1);
                Class<?> idType = meta.idField().field().getType();

                // if/else, not ternary: mixed int/long branches get promoted
                // to long and boxed as Long, which breaks int id fields
                Object idValue;
                if (idType == int.class || idType == Integer.class) {
                    idValue = (int) key;
                } else {
                    idValue = key;
                }
                meta.setIdValue(entity, idValue);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert: " + sql, e);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> void insertAll(T... entities) {
        // Must convert explicitly: a T[] argument matches this varargs overload
        // itself, so calling insertAll(entities) would recurse forever
        insertAll(Arrays.asList(entities));
    }

    public <T> List<T> query(String sql, Class<T> type, Object... params) {
        return query(sql, AutoMapper.of(type), params);
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> results = query(sql, mapper, params);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public <T> Optional<T> queryOne(String sql, Class<T> type, Object... params) {
        return queryOne(sql, AutoMapper.of(type), params);
    }

    private void bindParams(PreparedStatement stmt, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
    }

    void commit() {
        try {
            connection.commit();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to commit transaction", e);
        }
    }

    void rollback() {
        try {
            connection.rollback();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to rollback transaction", e);
        }
    }

    void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to close connection", e);
        }
    }
}
