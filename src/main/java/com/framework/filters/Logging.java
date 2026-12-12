package com.framework.filters;

import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.routing.Filter;
import com.framework.routing.FilterChain;

/**
 * Morgan-style request logger (the npm middleware, Java edition).
 * Built-in utility filter: one colored line per completed request:
 *
 *   GET /feed 200 4.13 ms - 1.2kb
 *
 * Attach with @Use(Logging.class).
 */
public class Logging implements Filter {

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";

    @Override
    public Response doFilter(Request req, FilterChain chain) {
        long start = System.currentTimeMillis();
        Response res = chain.next(req);
        log(req, res, System.currentTimeMillis() - start);
        return res;
    }

    private void log(Request req, Response res, long ms) {
        String method = color(methodColor(req.getMethod()), req.getMethod());
        String path = BOLD + req.getPath() + RESET;
        String statusText = color(statusColor(res.getStatusCode()), String.valueOf(res.getStatusCode()));
        String size = bytes(res.getBody() == null ? 0 : res.getBody().length);

        System.out.println(method + " " + path + " " + statusText + " " + ms + " ms - " + size);
    }

    // --- One-line formatting helpers ---

    private static String color(int code, String text) {
        return "\u001B[" + code + "m" + text + RESET;
    }

    private static int methodColor(String method) {
        return switch (method) {
            case "GET" -> 34;          // blue
            case "POST" -> 33;         // yellow
            case "PUT", "PATCH" -> 35; // magenta
            case "DELETE" -> 31;       // red
            default -> 36;             // cyan
        };
    }

    private static int statusColor(int status) {
        if (status < 300) return 32; // green
        if (status < 400) return 36; // cyan
        if (status < 500) return 33; // yellow
        return 31;                   // red
    }

    private static String bytes(int n) {
        if (n < 1024) return n + "b";
        return "%.1fkb".formatted(n / 1024.0);
    }
}
