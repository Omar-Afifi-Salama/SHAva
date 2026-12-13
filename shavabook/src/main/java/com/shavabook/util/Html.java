package com.shavabook.util;

public final class Html {

    private Html() {}

    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }

    public static String formatDate(String isoTimestamp) {
        if (isoTimestamp == null || isoTimestamp.length() < 16) {
            return "";
        }
        return isoTimestamp.substring(0, 16).replace("T", " ");
    }
}
