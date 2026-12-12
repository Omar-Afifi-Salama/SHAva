package com.framework.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class Request {

    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final String path;
    private final String method;

    private final Map<String, String> headers;
    private final Map<String, String> cookies;
    private final Map<String, String> pathParams;
    private final Map<String, String> queryParams;
    private final Map<String, String> bodyParams;
    private final Map<String, Object> attributes = new HashMap<>(); // filter controller state

    private String rawBody; // json

    public Request(
        String path,
        String method,
        Map<String, String> headers,
        Map<String, String> cookies,
        Map<String, String> pathParams,
        Map<String, String> queryParams,
        Map<String, String> bodyParams
    ) {
        this.path = path != null ? path : "/";
        this.method = method != null ? method.toUpperCase() : "GET";

        this.headers = headers != null ? headers : new HashMap<>();
        this.cookies = cookies != null ? cookies : new HashMap<>();
        this.pathParams = pathParams != null ? pathParams : new HashMap<>();
        this.queryParams = queryParams != null ? queryParams : new HashMap<>();
        this.bodyParams = bodyParams != null ? bodyParams : new HashMap<>();
    }

    public Request(String path, String method) {
        this(path, method, null, null, null, null, null);
    }

    public String getPath() {
        return path;
    }

    public String getMethod() {
        return method;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public Map<String, String> getCookies() {
        return cookies;
    }

    public Map<String, String> getPathParams() {
        return pathParams;
    }

    public Map<String, String> getQueryParams() {
        return queryParams;
    }

    public Map<String, String> getBodyParams() {
        return bodyParams;
    }

    public String getRawBody() {
        return rawBody;
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public String getHeader(String key) {
        return headers.get(key);
    }

    public String getCookie(String key) {
        return cookies.get(key);
    }

    public String getPathParam(String key) {
        return pathParams.get(key);
    }

    public String getQueryParam(String key) {
        return queryParams.get(key);
    }

    public String getBodyParam(String key) {
        return bodyParams.get(key);
    }

    public Object getAttribute(String key) {
        return attributes.get(key);
    }

    // combined param lookup
    public String param(String key) {
        String value = pathParams.get(key);
        if (value == null) value = queryParams.get(key);
        if (value == null) value = bodyParams.get(key);
        return value;
    }

    public Request setHeader(String header, String value) {
        this.headers.put(header, value);
        return this;
    }

    public Request setCookie(String key, String value) {
        this.cookies.put(key, value);
        return this;
    }

    public Request setPathParams(Map<String, String> params) {
        if (params != null) this.pathParams.putAll(params);
        return this;
    }

    public Request setRawBody(String rawBody) {
        this.rawBody = rawBody;
        return this;
    }

    public Request setAttribute(String key, String value) {
        this.attributes.put(key, value);
        return this;
    }

    public Map<String, Object> jsonBody() {
        if (rawBody == null || rawBody.isBlank()) {
            return null;
        }

        try {
            return GSON.fromJson(rawBody, MAP_TYPE);
        } catch (JsonParseException e) {
            return null;
        }
    }

    public <T> T jsonBody(Class<T> type) {
        if (rawBody == null || rawBody.isBlank()) return null;
        try {
            return GSON.fromJson(rawBody, type);
        } catch (JsonParseException e) {
            return null;
        }
    }

    // filter controller state
    public Map<String, Object> attributes() {
        return attributes;
    }
}
