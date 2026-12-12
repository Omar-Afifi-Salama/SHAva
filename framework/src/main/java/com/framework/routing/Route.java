package com.framework.routing;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Route {

    private final String httpMethod;
    private final Pattern pathPattern;
    private final List<String> paramNames;
    private final Object controllerInstance;
    private final Method targetMethod;
    private final List<Filter> filters;

    public Route(
        String httpMethod,
        Pattern pathPattern,
        List<String> paramNames,
        Object controllerInstance,
        Method targetMethod,
        List<Filter> filters
    ) {
        this.httpMethod = httpMethod != null ? httpMethod.toUpperCase() : "GET";
        this.pathPattern = pathPattern;
        this.paramNames = paramNames != null ? paramNames : Collections.emptyList();
        this.controllerInstance = controllerInstance;
        this.targetMethod = targetMethod;
        this.filters = filters != null ? filters : Collections.emptyList();
    }

    // path shape match
    public boolean matchesPath(String requestPath) {
        return this.pathPattern.matcher(requestPath).matches();
    }

    // method match
    public boolean matchesMethod(String method) {
        if (this.httpMethod.equalsIgnoreCase(method)) {
            return true;
        }

        return "GET".equals(this.httpMethod) && "HEAD".equalsIgnoreCase(method);
    }

    public boolean matches(String method, String requestPath) {
        return matchesMethod(method) && matchesPath(requestPath);
    }

    // :id -> {"id": "42"}
    public Map<String, String> extractPathParams(String requestPath) {
        Map<String, String> params = new HashMap<>();
        Matcher matcher = this.pathPattern.matcher(requestPath);

        if (matcher.matches()) {
            for (int i = 0; i < paramNames.size(); i++) {
                params.put(paramNames.get(i), matcher.group(i + 1));
            }
        }

        return params;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public Pattern getPathPattern() {
        return pathPattern;
    }

    public List<String> getParamNames() {
        return paramNames;
    }

    public Object getControllerInstance() {
        return controllerInstance;
    }

    public Method getTargetMethod() {
        return targetMethod;
    }

    public List<Filter> getFilters() {
        return filters;
    }
}
