package com.framework.data;

import java.util.regex.Pattern;

public class NamingUtils {

    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");

    public static String toSnakeCase(String input) {
        if (input == null) return null;

        StringBuilder sb = new StringBuilder(input.length() * 2);

        for (int i = 0; i < input.length(); i++) {
            char current = input.charAt(i);

            boolean isNewWord =
                i > 0 &&
                Character.isLowerCase(input.charAt(i - 1)) &&
                Character.isUpperCase(current);

            if (isNewWord) {
                sb.append('_');
            }

            sb.append(Character.toLowerCase(current));
        }

        return sb.toString();
    }

    public static boolean isSafeIdentifier(String input) {
        return input != null && SAFE_IDENTIFIER.matcher(input).matches();
    }
}
