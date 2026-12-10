package com.framework.json;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal zero-dependency JSON support.
 *
 * serialize: objects -> JSON via reflection over instance fields (camelCase
 * keys — the JSON wire convention, deliberately different from the snake_case
 * database bridge). Supports String, numbers, Boolean, Map (object),
 * List (array), and null. Circular references throw; NaN/Infinity become null.
 *
 * parse: JSON text -> Map, List, String, Long, Double, Boolean, null.
 * Trailing content after the top-level value is an error.
 */
public final class Json {

    private static final Map<Class<?>, Field[]> FIELD_CACHE = new ConcurrentHashMap<>();

    private Json() {}

    // --- Serialization ---

    public static String serialize(Object value) {
        StringBuilder sb = new StringBuilder();
        write(sb, value, java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object value, Set<Object> active) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String s) {
            writeString(sb, s);
        } else if (value instanceof Boolean || value instanceof Integer || value instanceof Long) {
            sb.append(value);
        } else if (value instanceof Double d && (d.isNaN() || d.isInfinite())) {
            sb.append("null"); // NaN/Infinity are not legal JSON
        } else if (value instanceof Number n) {
            sb.append(n);
        } else if (value instanceof Map<?, ?> map) {
            writeMap(sb, map, active);
        } else if (value instanceof List<?> items) {
            writeList(sb, items, active);
        } else {
            writeObject(sb, value, active);
        }
    }

    private static void writeMap(StringBuilder sb, Map<?, ?> map, Set<Object> active) {
        sb.append('{');
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            writeString(sb, String.valueOf(entry.getKey()));
            sb.append(':');
            write(sb, entry.getValue(), active);
        }
        sb.append('}');
    }

    private static void writeList(StringBuilder sb, List<?> items, Set<Object> active) {
        sb.append('[');
        boolean first = true;
        for (Object item : items) {
            if (!first) sb.append(',');
            first = false;
            write(sb, item, active);
        }
        sb.append(']');
    }

    private static void writeObject(StringBuilder sb, Object value, Set<Object> active) {
        if (!active.add(value)) {
            throw new JsonException("Circular reference while serializing " + value.getClass().getName());
        }

        sb.append('{');
        boolean first = true;
        for (Field field : fieldsOf(value.getClass())) {
            try {
                if (!first) sb.append(',');
                first = false;
                writeString(sb, field.getName());
                sb.append(':');
                write(sb, field.get(value), active);
            } catch (IllegalAccessException e) {
                throw new JsonException("Failed to read field: " + field.getName(), e);
            }
        }
        sb.append('}');

        active.remove(value); // shared references are fine; only cycles throw
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append("\\u%04x".formatted((int) c)); // control chars are illegal raw
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    private static Field[] fieldsOf(Class<?> type) {
        return FIELD_CACHE.computeIfAbsent(type, t ->
            Arrays.stream(t.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()) && !Modifier.isTransient(f.getModifiers()))
                .peek(f -> f.setAccessible(true))
                .toArray(Field[]::new)
        );
    }

    // --- Parsing (recursive descent over a moving position) ---

    public static Object parse(String text) {
        Parser parser = new Parser(text);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.atEnd()) {
            throw new JsonException("Unexpected trailing content at position " + parser.position());
        }
        return value;
    }

    private static class Parser {
        private final String text;
        private int pos = 0;

        Parser(String text) {
            this.text = text;
        }

        int position() {
            return pos;
        }

        boolean atEnd() {
            return pos >= text.length();
        }

        void skipWhitespace() {
            while (!atEnd() && Character.isWhitespace(text.charAt(pos))) pos++;
        }

        private char peek() {
            if (atEnd()) throw new JsonException("Unexpected end of JSON input");
            return text.charAt(pos);
        }

        private void expect(char c) {
            if (atEnd() || text.charAt(pos) != c) {
                throw new JsonException("Expected '" + c + "' at position " + pos);
            }
            pos++;
        }

        Object parseValue() {
            skipWhitespace();
            return switch (peek()) {
                case '{' -> parseObject();
                case '[' -> parseList();
                case '"' -> parseString();
                case 't' -> parseLiteral("true", Boolean.TRUE);
                case 'f' -> parseLiteral("false", Boolean.FALSE);
                case 'n' -> parseLiteral("null", null);
                default -> parseNumber();
            };
        }

        private Map<String, Object> parseObject() {
            expect('{');
            Map<String, Object> map = new java.util.LinkedHashMap<>();
            skipWhitespace();

            if (peek() == '}') {
                pos++;
                return map;
            }

            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                map.put(key, parseValue());
                skipWhitespace();

                char c = peek();
                if (c == ',') pos++;
                else if (c == '}') { pos++; return map; }
                else throw new JsonException("Expected ',' or '}' at position " + pos);
            }
        }

        private List<Object> parseList() {
            expect('[');
            List<Object> list = new java.util.ArrayList<>();
            skipWhitespace();

            if (peek() == ']') {
                pos++;
                return list;
            }

            while (true) {
                list.add(parseValue());
                skipWhitespace();

                char c = peek();
                if (c == ',') pos++;
                else if (c == ']') { pos++; return list; }
                else throw new JsonException("Expected ',' or ']' at position " + pos);
            }
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();

            while (true) {
                if (atEnd()) throw new JsonException("Unterminated string");
                char c = text.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                if (atEnd()) throw new JsonException("Unterminated escape sequence");

                char escape = text.charAt(pos++);
                switch (escape) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (pos + 4 > text.length()) {
                            throw new JsonException("Incomplete unicode escape at position " + pos);
                        }
                        String hex = text.substring(pos, pos + 4);
                        pos += 4;
                        try {
                            sb.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException e) {
                            throw new JsonException("Invalid unicode escape: \\u" + hex, e);
                        }
                    }
                    default -> throw new JsonException("Invalid escape: \\" + escape);
                }
            }
        }

        private Object parseLiteral(String literal, Object value) {
            if (text.startsWith(literal, pos)) {
                pos += literal.length();
                return value;
            }
            throw new JsonException("Invalid literal at position " + pos);
        }

        private Object parseNumber() {
            int start = pos;
            while (!atEnd() && "-+.eE0123456789".indexOf(text.charAt(pos)) >= 0) pos++;
            String raw = text.substring(start, pos);

            if (raw.isEmpty()) throw new JsonException("Invalid value at position " + start);
            try {
                if (raw.indexOf('.') >= 0 || raw.indexOf('e') >= 0 || raw.indexOf('E') >= 0) {
                    return Double.parseDouble(raw);
                }
                return Long.parseLong(raw);
            } catch (NumberFormatException e) {
                throw new JsonException("Invalid number '" + raw + "' at position " + start, e);
            }
        }
    }
}
