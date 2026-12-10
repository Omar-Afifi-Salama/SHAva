package com.framework.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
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

        EntityMeta meta = EntityMeta.of(entities.get(0).getClass());
        List<EntityMeta.ColumnField> fields = meta.regularFields();

        StringBuilder cols = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) cols.append(", ");
            cols.append(fields.get(i).columnName());
        }

        StringBuilder groups = new StringBuilder();
        for (int i = 0; i < entities.size(); i++) {
            if (i > 0) groups.append(", ");
            groups.append("(");
            for (int j = 0; j < fields.size(); j++) {
                if (j > 0) groups.append(", ");
                groups.append("?");
            }
            groups.append(")");
        }

        List<Object> params = new ArrayList<>();
        for (T entity : entities) {
            for (EntityMeta.ColumnField f : fields) {
                params.add(meta.getFieldValue(f, entity));
            }
        }

        String sql = "INSERT INTO %s (%s) VALUES %s".formatted(meta.tableName(), cols, groups);

        try (
            PreparedStatement stmt = connection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS
            )
        ) {
            bindParams(stmt, params.toArray());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                for (T entity : entities) {
                    if (!keys.next()) {
                        throw new DatabaseException(
                            "insertAll: fewer generated keys than entities",
                            null
                        );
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
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert batch: " + sql, e);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> void insertAll(T... entities) {
        insertAll(entities);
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
