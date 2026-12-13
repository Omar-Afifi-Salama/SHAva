package com.framework.http;

import com.framework.view.Transpiler;
import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

public class Response {

    public static final String DEFAULT_CONTENT_TYPE = "text/html; charset=UTF-8";
    private static final Gson GSON = new Gson();

    private int statusCode = 200;
    private final Map<String, String> headers = defaultHeaders();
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

    public int getStatusCode() {
        return statusCode;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public byte[] getBody() {
        return body;
    }

    public String getContentType() {
        return headers.getOrDefault("Content-Type", DEFAULT_CONTENT_TYPE);
    }

    public Response setStatusCode(int statusCode) {
        this.statusCode = statusCode;
        return this;
    }

    public Response setContentType(String contentType) {
        return setHeader("Content-Type", contentType);
    }

    public Response setBody(byte[] body) {
        this.body = body != null ? body : new byte[0];
        return this;
    }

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

    public Response setCookie(String name, String value) {
        return setCookie(name, value, "Path=/");
    }

    public Response setCookie(String name, String value, String attributes) {
        String cookie = name + "=" + value;

        if (attributes != null && !attributes.isBlank()) {
            cookie += "; " + attributes;
        }

        this.headers.merge("Set-Cookie", cookie, (existing, add) -> existing + "\n" + add);
        return this;
    }

    public static Response html(String html) {
        return new Response().setContentType("text/html; charset=UTF-8").setBody(html);
    }

    public static Response text(String text) {
        return new Response().setContentType("text/plain; charset=UTF-8").setBody(text);
    }

    public static Response json(Object value) {
        return new Response().setContentType("application/json").setBody(GSON.toJson(value));
    }

    public static Response jsonRaw(String serializedJson) {
        // deliberate raw JSON
        return new Response().setContentType("application/json").setBody(serializedJson);
    }

    public static Response redirect(String url) {
        return new Response().setStatusCode(302).setHeader("Location", url);
    }

    /** Renders a .shava template through the view pipeline; the context map seeds template globals. */
    public static Response shava(String viewName, Map<String, Object> context) {
        try {
            Transpiler transpiler = Transpiler.fromFile(Path.of("views", viewName), context);
            return html(transpiler.transpile());
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return html("<h1>Template error</h1><pre>" + escape(message) + "</pre>").setStatusCode(500);
        }
    }

    public static Response error(int code, String message) {
        return new Response()
            .setStatusCode(code)
            .setContentType("text/html; charset=UTF-8")
            .setBody("<h1>" + code + " Error</h1><p>" + escape(message) + "</p>");
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static Map<String, String> defaultHeaders() {
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        headers.put("Content-Type", DEFAULT_CONTENT_TYPE);
        return headers;
    }
}
