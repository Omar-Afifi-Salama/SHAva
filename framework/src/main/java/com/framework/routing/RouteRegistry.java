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
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RouteRegistry {

    private final List<Route> routes = new ArrayList<>();
    private final StaticFileHandler staticFileHandler = new StaticFileHandler("public");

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
            System.out.println(
                "Warning: " + ControllerClass.getName() + " has no @Controller annotation; skipped"
            );
            return;
        }

        try {
            Object controllerInstance = ControllerClass.getDeclaredConstructor().newInstance();

            Controller controllerAnnotation = ControllerClass.getAnnotation(Controller.class);
            String basePath = controllerAnnotation.value();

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

                    if (
                        method.getParameterCount() != 1 ||
                        method.getParameterTypes()[0] != Request.class
                    ) {
                        throw new RuntimeException(
                            "Handler must take exactly one (Request) parameter: " +
                                ControllerClass.getName() +
                                "#" +
                                method.getName()
                        );
                    }

                    List<String> paramNames = new ArrayList<>();
                    Pattern pathPattern = compilePathToRegex(fullPath, paramNames);

                    // fast fail for duplication
                    for (Route existing : routes) {
                        if (
                            existing.getHttpMethod().equals(httpMethod) &&
                            existing.getPathPattern().pattern().equals(pathPattern.pattern())
                        ) {
                            throw new RuntimeException(
                                "Duplicate route " +
                                    httpMethod +
                                    " " +
                                    fullPath +
                                    " in " +
                                    ControllerClass.getName() +
                                    "#" +
                                    method.getName()
                            );
                        }
                    }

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

            // more specific routes first
            routes.sort(Comparator.comparingInt(RouteRegistry::specificity));
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(
                "Controller " + ControllerClass.getName() + " needs a public no-arg constructor",
                e
            );
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(
                "Could not instantiate controller " +
                    ControllerClass.getName() +
                    ", is it a non-static inner class or abstract class?",
                e
            );
        } catch (Exception e) {
            throw new RuntimeException(
                "Failed to register controller: " + ControllerClass.getName(),
                e
            );
        }
    }

    public Response dispatch(Request req) {
        String path = req.getPath();

        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        Set<String> allowedMethods = new LinkedHashSet<>();

        for (Route route : routes) {
            if (!route.matchesPath(path)) {
                continue;
            }

            if (route.matchesMethod(req.getMethod())) {
                Map<String, String> pathParams = route.extractPathParams(path);
                req.setPathParams(pathParams);

                FilterChain chain = new FilterChain(
                    route.getFilters(),
                    route.getControllerInstance(),
                    route.getTargetMethod(),
                    errorHandler
                );

                return chain.next(req);
            }

            // right path but wrong method
            allowedMethods.add(route.getHttpMethod());
        }

        if ("GET".equalsIgnoreCase(req.getMethod())) {
            Response staticRes = staticFileHandler.serve(path);

            if (staticRes != null) {
                return staticRes;
            }
        }

        if (!allowedMethods.isEmpty()) {
            return Response.error(405, "Method Not Allowed").setHeader(
                "Allow",
                String.join(", ", allowedMethods)
            );
        }

        if (notFoundHandler != null) {
            try {
                return notFoundHandler.apply(req);
            } catch (Exception ignored) {}
        }

        return Response.error(404, "Page Not Found");
    }

    // param and wildcard-heavy routes are less specific
    private static int specificity(Route route) {
        int params = route.getParamNames().size();

        return route.getPathPattern().pattern().contains(".*") ? params + 1 : params;
    }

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

        String finalRegex = regexBuffer.toString().replace("*", ".*") + "$";
        return Pattern.compile(finalRegex);
    }

    private List<Filter> instantiateFilters(Use useAnnotation) {
        List<Filter> filterInstances = new ArrayList<>();

        if (useAnnotation == null) {
            return filterInstances;
        }

        for (Class<? extends Filter> filterClass : useAnnotation.value()) {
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
