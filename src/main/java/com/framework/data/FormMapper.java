package com.framework.data;

import com.framework.annotations.data.Required;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Binds HTTP form parameters onto a model instance — the request-side mirror
 * of AutoMapper (which maps database rows onto models).
 *
 * Binding rules:
 *  - params are matched to fields by snake_case name (userId -> user_id)
 *  - absent params leave the field at its constructor default
 *  - blank values bind as null for boxed types; primitives are skipped
 *  - booleans follow checkbox semantics: "on"/"true"/"1"/"yes" -> true,
 *    anything else present -> false, absent -> default
 *  - unsupported field types are skipped (single-value, flat models only)
 */
public class FormMapper<T> {

    private static final Map<Class<?>, FormMapper<?>> CACHE = new ConcurrentHashMap<>();

    private record FieldMeta(Field field, String paramName) {}

    private final Class<T> type;
    private final Constructor<T> constructor;
    private final FieldMeta[] fields;

    @SuppressWarnings("unchecked")
    public static <T> FormMapper<T> of(Class<T> type) {
        return (FormMapper<T>) CACHE.computeIfAbsent(type, FormMapper::new);
    }

    public static <T> T bind(Class<T> type, Map<String, String> params) {
        return FormMapper.of(type).bind(params);
    }

    private FormMapper(Class<T> type) {
        this.type = type;

        try {
            this.constructor = type.getDeclaredConstructor();
            this.constructor.setAccessible(true);

            this.fields = Arrays.stream(type.getDeclaredFields())
                .filter(
                    f ->
                        !Modifier.isStatic(f.getModifiers()) &&
                        !Modifier.isTransient(f.getModifiers())
                )
                .peek(f -> f.setAccessible(true))
                .map(f -> new FieldMeta(f, NamingUtils.toSnakeCase(f.getName())))
                .toArray(FieldMeta[]::new);
        } catch (NoSuchMethodException e) {
            throw new DatabaseException(type.getName() + " must have a no-arg constructor", e);
        }
    }

    public T bind(Map<String, String> params) {
        try {
            T instance = constructor.newInstance();

            for (FieldMeta meta : fields) {
                String raw = params.get(meta.paramName());

                if (raw == null || raw.isBlank()) {
                    if (meta.field().isAnnotationPresent(Required.class)) {
                        throw new BindException(
                            "Missing required field: " + meta.paramName(),
                            null
                        );
                    }
                }

                if (raw == null) {
                    continue; // absent param: field keeps its default
                }

                Object value = coerce(raw, meta.field().getType());
                if (value != null || !meta.field().getType().isPrimitive()) {
                    meta.field().set(instance, value);
                }
            }

            return instance;
        } catch (ReflectiveOperationException e) {
            throw new DatabaseException("Failed to bind form data onto " + type.getName(), e);
        }
    }

    private Object coerce(String raw, Class<?> targetType) {
        String value = raw.trim();

        if (value.isEmpty()) {
            return null; // blank input: boxed fields stay null, primitives skipped
        }
        if (targetType == String.class) {
            return raw;
        }
        if (targetType == int.class || targetType == Integer.class) {
            return parseInt(value);
        }
        if (targetType == long.class || targetType == Long.class) {
            return parseLong(value);
        }
        if (targetType == double.class || targetType == Double.class) {
            return parseDouble(value);
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return parseBoolean(value);
        }

        return null; // unsupported type: skipped (documented limitation)
    }

    private Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new BindException("Cannot parse '" + value + "' as int", e);
        }
    }

    private Long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BindException("Cannot parse '" + value + "' as long", e);
        }
    }

    private Double parseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new BindException("Cannot parse '" + value + "' as double", e);
        }
    }

    private Boolean parseBoolean(String value) {
        return switch (value.toLowerCase()) {
            case "true", "on", "1", "yes" -> true;
            default -> false;
        };
    }
}
