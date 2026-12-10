package com.framework.routing;

import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Delete;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Options;
import com.framework.annotations.http.Patch;
import com.framework.annotations.http.Post;
import com.framework.annotations.http.Put;
import com.framework.annotations.http.Use;
import com.framework.http.Request;
import com.framework.http.Response;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RouteRegistry {

    private final List<Route> routes = new ArrayList<>();
    private final StaticFileHandler staticFileHandler = new StaticFileHandler("public");

    // app handlers; null = built-in defaults
    private Function<Request, Response> notFoundHandler;
    private BiFunction<Request, Exception, Response> errorHandler;

    public void register(Class<?>... controllerClasses) {
        for (Class<?> controllerClass : controllerClasses) {
            registerController(controllerClass);
        }
    }

    public void setNotFoundHandler(Function<Request, Response> handler) {
        this.notFoundHandler = handler;
    }

    public void setErrorHandler(BiFunction<Request, Exception, Response> handler) {
        this.errorHandler = handler;
    }

    public void registerController(Class<?> ControllerClass) {
        if (!ControllerClass.isAnnotationPresent(Controller.class)) {
            return;
        }

        try {
            Object controllerInstance = ControllerClass.getDeclaredConstructor().newInstance();

            Controller controllerAnno = ControllerClass.getAnnotation(Controller.class);
            String basePath = controllerAnno.value();

            List<Filter> classFilters = instantiateFilters(
                ControllerClass.getAnnotation(Use.class)
            );

            for (Method method : ControllerClass.getDeclaredMethods()) {
                String httpMethod = null;
                String methodPath = null;

                if (method.isAnnotationPresent(Get.class)) {
                    httpMethod = "GET";
                    methodPath = method.getAnnotation(Get.class).value();
                } else if (method.isAnnotationPresent(Post.class)) {
                    httpMethod = "POST";
                    methodPath = method.getAnnotation(Post.class).value();
                } else if (method.isAnnotationPresent(Put.class)) {
                    httpMethod = "PUT";
                    methodPath = method.getAnnotation(Put.class).value();
                } else if (method.isAnnotationPresent(Delete.class)) {
                    httpMethod = "DELETE";
                    methodPath = method.getAnnotation(Delete.class).value();
                } else if (method.isAnnotationPresent(Patch.class)) {
                    httpMethod = "PATCH";
                    methodPath = method.getAnnotation(Patch.class).value();
                } else if (method.isAnnotationPresent(Options.class)) {
                    httpMethod = "OPTIONS";
                    methodPath = method.getAnnotation(Options.class).value();
                }

                if (httpMethod != null && methodPath != null) {
                    String fullPath = normalizePath(basePath, methodPath);

                    List<String> paramNames = new ArrayList<>();
                    Pattern pathPattern = compilePathToRegex(fullPath, paramNames);

                    List<Filter> methodFilters = instantiateFilters(
                        method.getAnnotation(Use.class)
                    );
                    List<Filter> combinedFilters = new ArrayList<>(classFilters);
                    combinedFilters.addAll(methodFilters);

                    routes.add(
                        new Route(
                            httpMethod,
                            pathPattern,
                            paramNames,
                            controllerInstance,
                            method,
                            combinedFilters
                        )
                    );
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(
                "Failed to register controller: " + ControllerClass.getName(),
                e
            );
        }
    }

    public Response dispatch(Request req) {
        for (Route route : routes) {
            if (route.matches(req.getMethod(), req.getPath())) {
                Map<String, String> pathParams = route.extractPathParams(req.getPath());
                req.setPathParams(pathParams);

                FilterChain chain = new FilterChain(
                    route.getFilters(),
                    route.getControllerInstance(),
                    route.getTargetMethod(),
                    errorHandler
                );

                return chain.next(req);
            }
        }

        if ("GET".equalsIgnoreCase(req.getMethod())) {
            Response staticRes = staticFileHandler.serve(req.getPath());
            if (staticRes != null) {
                return staticRes;
            }
        }

        // custom 404, floor to default on failure
        if (notFoundHandler != null) {
            try {
                return notFoundHandler.apply(req);
            } catch (Exception ignored) {
            }
        }
        return Response.error(404, "Page Not Found");
    }

    // --- Helpers ---

    private String normalizePath(String basePath, String methodPath) {
        String combined = (basePath + "/" + methodPath).replaceAll("/+", "/");
        if (combined.length() > 1 && combined.endsWith("/")) {
            combined = combined.substring(0, combined.length() - 1);
        }
        return combined.isEmpty() ? "/" : combined;
    }

    private Pattern compilePathToRegex(String path, List<String> paramNamesOut) {
        Pattern tokenPattern = Pattern.compile(":([a-zA-Z0-9_]+)");
        Matcher matcher = tokenPattern.matcher(path);

        StringBuffer regexBuffer = new StringBuffer("^");
        while (matcher.find()) {
            paramNamesOut.add(matcher.group(1));
            matcher.appendReplacement(regexBuffer, "([^/]+)");
        }
        matcher.appendTail(regexBuffer);

        // :id -> capture group, * -> .*
        String finalRegex = regexBuffer.toString().replace("*", ".*") + "$";
        return Pattern.compile(finalRegex);
    }

    private List<Filter> instantiateFilters(Use useAnno) {
        List<Filter> filterInstances = new ArrayList<>();
        if (useAnno == null) {
            return filterInstances;
        }

        for (Class<? extends Filter> filterClass : useAnno.value()) {
            try {
                filterInstances.add(filterClass.getDeclaredConstructor().newInstance());
            } catch (Exception e) {
                throw new RuntimeException(
                    "Failed to instantiate filter: " + filterClass.getName(),
                    e
                );
            }
        }
        return filterInstances;
    }
}
