package com.framework.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NamingUtilsTest {

    @Test
    void convertsCamelCaseToSnakeCase() {
        assertEquals("user_name", NamingUtils.toSnakeCase("userName"));
        assertEquals("created_at", NamingUtils.toSnakeCase("createdAt"));
        assertEquals("id", NamingUtils.toSnakeCase("id"));
    }

    @Test
    void leavesSnakeCaseInputUnchanged() {
        assertEquals("user_name", NamingUtils.toSnakeCase("user_name"));
        assertEquals("plain", NamingUtils.toSnakeCase("plain"));
    }

    @Test
    void handlesNullInput() {
        assertEquals(null, NamingUtils.toSnakeCase(null));
    }

    @Test
    void acceptsValidIdentifiers() {
        assertTrue(NamingUtils.isSafeIdentifier("user_name"));
        assertTrue(NamingUtils.isSafeIdentifier("_private"));
        assertTrue(NamingUtils.isSafeIdentifier("col2"));
    }

    @Test
    void rejectsInjectionAttempts() {
        assertFalse(NamingUtils.isSafeIdentifier("id; DROP TABLE users"));
        assertFalse(NamingUtils.isSafeIdentifier("name--"));
        assertFalse(NamingUtils.isSafeIdentifier("2col"));
        assertFalse(NamingUtils.isSafeIdentifier(null));
    }
}
