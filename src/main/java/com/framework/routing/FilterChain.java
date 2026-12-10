package com.framework.routing;

import com.framework.http.Request;
import com.framework.http.Response;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;

public class FilterChain {

    private final List<Filter> filters;
    private final Object controllerInstance;
    private final Method targetMethod;
    private final BiFunction<Request, Exception, Response> errorHandler;
    private int index = 0;

    public FilterChain(
        List<Filter> filters,
        Object controllerInstance,
        Method targetMethod,
        BiFunction<Request, Exception, Response> errorHandler
    ) {
        this.filters = filters != null ? filters : Collections.emptyList();
        this.controllerInstance = controllerInstance;
        this.targetMethod = targetMethod;
        this.errorHandler = errorHandler;
    }

    public Response next(Request req) {
        // Execute filters sequentially if any remain
        if (index < filters.size()) {
            Filter currentFilter = filters.get(index++);
            return currentFilter.doFilter(req, this);
        }

        // Once filters are exhausted, invoke the target controller method
        try {
            Object result = targetMethod.invoke(controllerInstance, req);

            if (result instanceof Response res) {
                return res;
            } else if (result instanceof String html) {
                return Response.html(html);
            }

            return Response.error(500, "Unsupported Controller Return Type");
        } catch (Exception e) {
            // Unwrap reflection's InvocationTargetException: the controller's own
            // exception is the one the app handler should see
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            Exception error = cause instanceof Exception ex ? ex : new Exception(cause);

            if (errorHandler != null) {
                try {
                    return errorHandler.apply(req, error);
                } catch (Exception handlerFailure) {
                    // Floor: a crashing error handler must not hide the original
                    // failure — fall back to the built-in 500
                }
            }
            return Response.error(500, "Controller Error: " + cause.getMessage());
        }
    }
}
