package com.framework.data;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Table;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class EntityMeta {

    public record ColumnField(Field field, String columnName) {}

    private static final Map<Class<?>, EntityMeta> CACHE = new ConcurrentHashMap<>();

    private final String tableName;
    private final ColumnField idField;
    private final boolean autoIncrement;
    private final List<ColumnField> regularFields;

    public static EntityMeta of(Class<?> type) {
        return CACHE.computeIfAbsent(type, EntityMeta::new);
    }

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
        Set<String> seenColumns = new HashSet<>();

        for (Field field : type.getDeclaredFields()) {
            if (
                Modifier.isStatic(field.getModifiers()) ||
                Modifier.isTransient(field.getModifiers())
            ) {
                continue;
            }

            field.setAccessible(true);
            String colName = NamingUtils.toSnakeCase(field.getName());

            if (!seenColumns.add(colName)) {
                throw new DatabaseException(
                    type.getName() + " maps two fields to the same column '" + colName + "'",
                    null
                );
            }

            Id idAnnotation = field.getAnnotation(Id.class);
            if (idAnnotation != null) {
                if (foundId != null) {
                    throw new DatabaseException(
                        type.getName() + " has more than one @Id field",
                        null
                    );
                }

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

    public List<ColumnField> allFields() {
        List<ColumnField> all = new ArrayList<>();

        all.add(idField);
        all.addAll(regularFields);

        return all;
    }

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
