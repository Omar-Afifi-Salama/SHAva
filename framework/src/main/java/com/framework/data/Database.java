package com.framework.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public class Database {

    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private final DataSource dataSource;

    public Database(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public int execute(String sql, Object... params) {
        try (
            Connection conn = dataSource.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            bindParams(stmt, params);
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to execute: " + sql, e);
        }
    }

    public long insertAndReturnId(String sql, Object... params) {
        try (
            Connection conn = dataSource.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
        ) {
            bindParams(stmt, params);
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new DatabaseException("No generated key returned for: " + sql, null);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert: " + sql, e);
        }
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (
            Connection conn = dataSource.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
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

    public <T> List<T> query(String sql, Class<T> type, Object... params) {
        return query(sql, rs -> Mapper.row(rs, type), params);
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> results = query(sql, mapper, params);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public <T> Optional<T> queryOne(String sql, Class<T> type, Object... params) {
        return queryOne(sql, rs -> Mapper.row(rs, type), params);
    }

    private void bindParams(PreparedStatement stmt, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
    }

    public <T> T save(T entity) {
        EntityMeta meta = EntityMeta.of(entity.getClass());
        Object idValue = meta.getIdValue(entity);

        boolean isNew = meta.isAutoIncrement()
            ? idValue == null || (idValue instanceof Number n && n.longValue() == 0L)
            : !idExists(meta, idValue);

        if (entity instanceof SaveHook hook) {
            hook.beforeSave();
        }

        if (isNew) {
            insert(entity, meta);
        } else {
            update(entity, meta, idValue);
        }

        if (entity instanceof SaveHook hook) {
            hook.afterSave();
        }

        return entity;
    }

    private boolean idExists(EntityMeta meta, Object idValue) {
        String sql = "SELECT COUNT(*) FROM %s WHERE %s = ?".formatted(
            meta.tableName(),
            meta.idField().columnName()
        );
        return queryOne(sql, rs -> rs.getLong(1), idValue).orElse(0L) > 0;
    }

    private void insert(Object entity, EntityMeta meta) {
        Object idValue = meta.getIdValue(entity);

        if (!meta.isAutoIncrement() && idValue == null) {
            throw new DatabaseException(
                entity.getClass().getName() + " has a manual @Id — set it before save()",
                null
            );
        }

        ColumnValues cv = columnValues(entity, meta, !meta.isAutoIncrement());

        String sql = "INSERT INTO %s (%s) VALUES (%s)".formatted(
            meta.tableName(),
            String.join(", ", cv.columns()),
            String.join(", ", java.util.Collections.nCopies(cv.columns().size(), "?"))
        );

        if (meta.isAutoIncrement()) {
            long generatedId = insertAndReturnId(sql, cv.values().toArray());
            Class<?> idType = meta.idField().field().getType();

            if (idType == int.class || idType == Integer.class) {
                meta.setIdValue(entity, (int) generatedId);
            } else {
                meta.setIdValue(entity, generatedId);
            }
        } else {
            execute(sql, cv.values().toArray());
        }
    }

    private void update(Object entity, EntityMeta meta, Object idValue) {
        ColumnValues cv = columnValues(entity, meta, false);

        List<String> assignments = cv
            .columns()
            .stream()
            .map(c -> c + " = ?")
            .toList();

        List<Object> params = new ArrayList<>(cv.values());
        params.add(idValue); // WHERE id = ?

        String sql = "UPDATE %s SET %s WHERE %s = ?".formatted(
            meta.tableName(),
            String.join(", ", assignments),
            meta.idField().columnName()
        );

        execute(sql, params.toArray());
    }

    private ColumnValues columnValues(Object entity, EntityMeta meta, boolean includeId) {
        List<String> columns = new ArrayList<>();
        List<Object> values = new ArrayList<>();

        for (EntityMeta.ColumnField col : meta.regularFields()) {
            columns.add(col.columnName());
            values.add(meta.getFieldValue(col, entity));
        }

        if (includeId) {
            columns.add(meta.idField().columnName());
            values.add(meta.getIdValue(entity));
        }

        return new ColumnValues(columns, values);
    }

    private record ColumnValues(List<String> columns, List<Object> values) {}

    public boolean delete(Object entity) {
        EntityMeta meta = EntityMeta.of(entity.getClass());
        Object idValue = meta.getIdValue(entity);

        if (idValue == null) {
            throw new DatabaseException("Cannot delete entity with null @Id", null);
        }

        String sql = "DELETE FROM %s WHERE %s = ?".formatted(
            meta.tableName(),
            meta.idField().columnName()
        );

        return execute(sql, idValue) > 0;
    }

    public <T> Optional<T> findById(Class<T> type, Object id) {
        EntityMeta meta = EntityMeta.of(type);

        String sql = "SELECT * FROM %s WHERE %s = ?".formatted(
            meta.tableName(),
            meta.idField().columnName()
        );

        return queryOne(sql, type, id);
    }

    public <T> Query<T> from(Class<T> type) {
        return new Query<>(this, type);
    }
}
