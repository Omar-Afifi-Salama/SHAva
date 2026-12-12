package com.framework.data;

import com.framework.annotations.data.Required;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns data into model objects, in both directions:
 * row()   reads a ResultSet row (SELECT results),
 * bind()  reads form params (request bodies).
 * Both use the same EntityMeta metadata and one per-class cache.
 */
public final class Mapper {

    /** Thrown when form input is missing a @Required field or has an unparseable value. */
    public static class BindException extends RuntimeException {

        public BindException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // primitive -> wrapper, for rs.getObject(index, type)
    private static final Map<Class<?>, Class<?>> BOXED = Map.of(
        int.class, Integer.class,
        long.class, Long.class,
        double.class, Double.class,
        float.class, Float.class,
        boolean.class, Boolean.class,
        byte.class, Byte.class,
        short.class, Short.class,
        char.class, Character.class
    );

    private static final Map<Class<?>, Constructor<?>> CONSTRUCTORS = new ConcurrentHashMap<>();

    private Mapper() {}

    // --- Read side: ResultSet row -> object ---

    public static <T> T row(ResultSet rs, Class<T> type) throws SQLException {
        Map<String, Integer> columns = columnIndexes(rs);
        EntityMeta meta = EntityMeta.of(type);
        T instance = newInstance(type);

        for (EntityMeta.ColumnField col : meta.allFields()) {
            Integer index = columns.get(col.columnName());

            if (index != null) {
                Object value = readColumn(rs, index, col.field().getType());

                if (value != null || !col.field().getType().isPrimitive()) {
                    setField(col.field(), instance, value);
                }
            }
        }

        return instance;
    }

    // --- Write side: form params -> object ---

    public static <T> T bind(Class<T> type, Map<String, String> params) {
        EntityMeta meta = EntityMeta.of(type);
        T instance = newInstance(type);

        for (EntityMeta.ColumnField col : meta.regularFields()) { // no @Id: forms never set the key
            Field field = col.field();
            String raw = params.get(col.columnName());

            if (raw == null || raw.isBlank()) {
                if (field.isAnnotationPresent(Required.class)) {
                    throw new BindException("Missing required field: " + col.columnName(), null);
                }
            }

            if (raw == null) {
                continue; // absent param: field keeps its default
            }

            Object value = coerce(raw, field.getType());
            if (value != null || !field.getType().isPrimitive()) {
                setField(field, instance, value);
            }
        }

        return instance;
    }

    // --- Shared reflection helpers ---

    private static <T> T newInstance(Class<T> type) {
        try {
            @SuppressWarnings("unchecked")
            T instance = (T) CONSTRUCTORS
                .computeIfAbsent(type, Mapper::newConstructor)
                .newInstance();
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new DatabaseException("Failed to instantiate " + type.getName(), e);
        }
    }

    private static Constructor<?> newConstructor(Class<?> type) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor;
        } catch (NoSuchMethodException e) {
            throw new DatabaseException(type.getName() + " must have a no-arg constructor", e);
        }
    }

    private static void setField(Field field, Object target, Object value) {
        try {
            field.set(target, value);
        } catch (IllegalAccessException e) {
            throw new DatabaseException("Failed to write field: " + field.getName(), e);
        }
    }

    // --- Row helpers ---

    private static Map<String, Integer> columnIndexes(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int count = meta.getColumnCount();

        Map<String, Integer> map = new HashMap<>(count);
        for (int i = 1; i <= count; i++) {
            map.put(meta.getColumnLabel(i).toLowerCase(), i);
        }

        return map;
    }

    private static Object readColumn(ResultSet rs, int index, Class<?> targetType) throws SQLException {
        if (targetType == boolean.class || targetType == Boolean.class) {
            Object raw = rs.getObject(index);

            if (raw == null) return null;
            if (raw instanceof Number num) return num.intValue() != 0;
            return rs.getBoolean(index);
        }

        return rs.getObject(index, BOXED.getOrDefault(targetType, targetType));
    }

    // --- Form helpers ---

    private static Object coerce(String raw, Class<?> targetType) {
        String value = raw.trim();

        if (value.isEmpty()) {
            return null; // blank input: boxed fields stay null, primitives skipped
        }
        if (targetType == String.class) {
            return raw;
        }
        if (targetType == int.class || targetType == Integer.class) {
            return parseNumber(value, "int");
        }
        if (targetType == long.class || targetType == Long.class) {
            return parseNumber(value, "long");
        }
        if (targetType == double.class || targetType == Double.class) {
            return parseNumber(value, "double");
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return parseBoolean(value);
        }

        return null; // unsupported type: skipped (documented limitation)
    }

    private static Object parseNumber(String value, String typeName) {
        try {
            return switch (typeName) {
                case "int" -> Integer.parseInt(value);
                case "long" -> Long.parseLong(value);
                default -> Double.parseDouble(value);
            };
        } catch (NumberFormatException e) {
            throw new BindException("Cannot parse '" + value + "' as " + typeName, e);
        }
    }

    private static Boolean parseBoolean(String value) {
        return switch (value.toLowerCase()) {
            case "true", "on", "1", "yes" -> true;
            default -> false;
        };
    }
}
