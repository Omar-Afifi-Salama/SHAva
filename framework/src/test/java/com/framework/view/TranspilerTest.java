package com.framework.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class TranspilerTest {

    @Test
    void rendersTagsAttributesAndText() {
        String html = new Transpiler("#div(class: 'card') { #p() { yield 'Hello SHAva'; } }")
            .transpile();

        assertTrue(html.startsWith("<!DOCTYPE html>"));
        assertTrue(html.contains("<div class=\"card\">"));
        assertTrue(html.contains("Hello SHAva"));
        assertTrue(html.contains("</div>"));
    }

    @Test
    void globalsAreAvailableAsVariables() {
        String html = new Transpiler(
            "#p() { yield 'Welcome back, ' + name; }",
            Map.of("name", "omar")
        ).transpile();

        assertTrue(html.contains("Welcome back, omar"));
    }

    @Test
    void interpolatedValuesAreHtmlEscaped() {
        String html = new Transpiler(
            "#p() { yield 'say: ' + comment; }",
            Map.of("comment", "<script>alert(1)</script>")
        ).transpile();

        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertFalse(html.contains("<script>"));
    }

    @Test
    void ifStatementsPickTheMatchingBranch() {
        String source =
            "#div() { if (admin) { #span() { yield 'admin'; } } else { #span() { yield 'guest'; } } }";

        String taken = new Transpiler(source, Map.of("admin", true)).transpile();
        String skipped = new Transpiler(source, Map.of("admin", false)).transpile();

        assertTrue(taken.contains("admin"));
        assertFalse(taken.contains("guest"));
        assertTrue(skipped.contains("guest"));
        assertFalse(skipped.contains(">admin<"));
    }

    @Test
    void voidTagsRenderWithoutClosingTags() {
        String html = new Transpiler("#div() { #hr(); }").transpile();

        assertTrue(html.contains("<hr>"));
        assertFalse(html.contains("</hr>"));
    }

    @Test
    void attributeValuesAreEscaped() {
        String html = new Transpiler(
            "#div(class: userClass) { }",
            Map.of("userClass", "x\" onmouseover=\"bad")
        ).transpile();

        assertTrue(html.contains("&quot;"));
    }
}
