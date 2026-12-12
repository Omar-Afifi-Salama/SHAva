package com.framework.http;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.framework.view.ShavaCompileException;
import com.framework.view.ViewEngine;
import com.google.gson.Gson;

public class Response {

    public static final String DEFAULT_CONTENT_TYPE = "text/html; charset=UTF-8";

    private static final Gson GSON = new Gson();

    private int statusCode = 200;
    private final Map<String, String> headers = new HashMap<>();
    private byte[] body = new byte[0];

    public Response() {}

    public Response(int statusCode, String contentType, byte[] body, Map<String, String> headers) {
        this.statusCode = statusCode;

        if (headers != null) {
            this.headers.putAll(headers);
        }

        if (contentType != null) {
            this.headers.put("Content-Type", contentType);
        }

        this.body = body != null ? body : new byte[0];
    }

    // Getters
    public int getStatusCode() {
        return statusCode;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public byte[] getBody() {
        return body;
    }

    // Content-Type is just a header — this is a convenience view over the one map.
    public String getContentType() {
        return headers.getOrDefault("Content-Type", DEFAULT_CONTENT_TYPE);
    }

    // Fluent Setters
    public Response setStatusCode(int statusCode) {
        this.statusCode = statusCode;
        return this;
    }

    public Response setContentType(String contentType) {
        return setHeader("Content-Type", contentType);
    }

    // For binary data (images, files)
    public Response setBody(byte[] body) {
        this.body = body != null ? body : new byte[0];
        return this;
    }

    // For text/string data (HTML, JSON, plain text)
    public Response setBody(String body) {
        if (body != null) {
            this.body = body.getBytes(StandardCharsets.UTF_8);
        }
        return this;
    }

    public Response setHeader(String header, String value) {
        this.headers.put(header, value);
        return this;
    }

    // --- Cookies ---

    /** Session cookie with default attributes: name=value; Path=/. */
    public Response setCookie(String name, String value) {
        return setCookie(name, value, "Path=/");
    }

    /** Cookie with explicit attributes, e.g. "Path=/; HttpOnly" or "Path=/; Max-Age=0". */
    public Response setCookie(String name, String value, String attributes) {
        String cookie = name + "=" + value;

        if (attributes != null && !attributes.isBlank()) {
            cookie += "; " + attributes;
        }

        return setHeader("Set-Cookie", cookie);
    }

    // Static Factory Helpers
    public static Response html(String html) {
        return new Response().setContentType("text/html; charset=UTF-8").setBody(html);
    }

    public static Response text(String text) {
        return new Response().setContentType("text/plain; charset=UTF-8").setBody(text);
    }

    public static Response json(String json) {
        return new Response().setContentType("application/json").setBody(json);
    }

    /** Serializes any object/map to JSON with proper escaping. */
    public static Response json(Object value) {
        return new Response().setContentType("application/json").setBody(GSON.toJson(value));
    }

    public static Response redirect(String url) {
        return new Response().setStatusCode(302).setHeader("Location", url);
    }

    /** Renders a .shava template; compile errors become a 500 page listing ALL of them. */
    public static Response shava(String viewName, Map<String, Object> context) {
        try {
            return html(ViewEngine.withDefaults().render(viewName, context));
        } catch (ShavaCompileException e) {
            return html("<h1>Template compile failed</h1><pre>" + escape(e.report) + "</pre>")
                .setStatusCode(500);
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static Response error(int code, String message) {
        return new Response()
            .setStatusCode(code)
            .setContentType("text/html; charset=UTF-8")
            .setBody("<h1>" + code + " Error</h1><p>" + message + "</p>");
    }
}
