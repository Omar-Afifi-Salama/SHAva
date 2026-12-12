package com.framework.data;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Table;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The single per-class reflection cache: reads a model's table name, @Id and
 * columns once, then serves Database, Query, AutoMapper and FormMapper.
 */
public class EntityMeta {

    public record ColumnField(Field field, String columnName) {}

    // --- Attributes ---

    private static final Map<Class<?>, EntityMeta> CACHE = new ConcurrentHashMap<>();

    private final String tableName;
    private final ColumnField idField;
    private final boolean autoIncrement;
    private final List<ColumnField> regularFields;

    // --- Factory Method ---

    public static EntityMeta of(Class<?> type) {
        return CACHE.computeIfAbsent(type, EntityMeta::new);
    }

    // --- Constructor ---

    private EntityMeta(Class<?> type) {
        Table tableAnnotation = type.getAnnotation(Table.class);

        if (tableAnnotation != null && !tableAnnotation.value().isBlank()) {
            this.tableName = tableAnnotation.value();
        } else {
            this.tableName = NamingUtils.toSnakeCase(type.getSimpleName());
        }

        ColumnField foundId = null;
        boolean isAutoIncrement = true;
        List<ColumnField> cols = new ArrayList<>();

        for (Field field : type.getDeclaredFields()) {
            if (
                Modifier.isStatic(field.getModifiers()) ||
                Modifier.isTransient(field.getModifiers())
            ) {
                continue;
            }

            field.setAccessible(true);
            String colName = NamingUtils.toSnakeCase(field.getName());

            Id idAnnotation = field.getAnnotation(Id.class);
            if (idAnnotation != null) {
                foundId = new ColumnField(field, colName);
                isAutoIncrement = idAnnotation.autoIncrement();
            } else {
                cols.add(new ColumnField(field, colName));
            }
        }

        if (foundId == null) {
            throw new DatabaseException(
                type.getName() + " must have a field annotated with @Id",
                null
            );
        }

        this.idField = foundId;
        this.autoIncrement = isAutoIncrement;
        this.regularFields = List.copyOf(cols);
    }

    // --- Getters ---

    public String tableName() {
        return tableName;
    }

    public ColumnField idField() {
        return idField;
    }

    public boolean isAutoIncrement() {
        return autoIncrement;
    }

    public List<ColumnField> regularFields() {
        return regularFields;
    }

    /** All column fields: the @Id first, then the regular columns. */
    public List<ColumnField> allFields() {
        List<ColumnField> all = new ArrayList<>();
        all.add(idField);
        all.addAll(regularFields);
        return all;
    }

    // --- Methods ---

    public Object getIdValue(Object entity) {
        return read(idField.field(), entity);
    }

    public void setIdValue(Object entity, Object value) {
        write(idField.field(), entity, value);
    }

    public Object getFieldValue(ColumnField col, Object entity) {
        return read(col.field(), entity);
    }

    private Object read(Field field, Object entity) {
        try {
            return field.get(entity);
        } catch (IllegalAccessException e) {
            throw new DatabaseException("Failed to read field: " + field.getName(), e);
        }
    }

    private void write(Field field, Object entity, Object value) {
        try {
            field.set(entity, value);
        } catch (IllegalAccessException e) {
            throw new DatabaseException("Failed to write field: " + field.getName(), e);
        }
    }
}
