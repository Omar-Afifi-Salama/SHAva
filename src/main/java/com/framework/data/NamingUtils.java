package com.framework.data;

import java.util.regex.Pattern;

/** Naming conventions: camelCase→snake_case for tables/columns, plus identifier checks. */
public class NamingUtils {

    private static final Pattern SAFE = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");

    public static String toSnakeCase(String input) {
        if (input == null) return null;

        StringBuilder sb = new StringBuilder(input.length() * 2);
        for (int i = 0; i < input.length(); i++) {
            boolean newWord = i > 0
                && Character.isLowerCase(input.charAt(i - 1))
                && Character.isUpperCase(input.charAt(i));

            if (newWord) sb.append('_');
            sb.append(Character.toLowerCase(input.charAt(i)));
        }
        return sb.toString();
    }

    public static boolean isSafeIdentifier(String input) {
        return input != null && SAFE.matcher(input).matches();
    }
}
