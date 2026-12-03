package com.framework.data;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Table;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    // --- Methods ---

    public Object getIdValue(Object entity) {
        try {
            return idField.field().get(entity);
        } catch (IllegalAccessException e) {
            throw new DatabaseException("Failed to read @Id field", e);
        }
    }

    public void setIdValue(Object entity, Object value) {
        try {
            idField.field().set(entity, value);
        } catch (IllegalAccessException e) {
            throw new DatabaseException("Failed to write @Id field", e);
        }
    }

    public Object getFieldValue(ColumnField col, Object entity) {
        try {
            return col.field().get(entity);
        } catch (IllegalAccessException e) {
            throw new DatabaseException("Failed to read field: " + col.columnName(), e);
        }
    }
}
