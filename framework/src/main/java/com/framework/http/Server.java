package com.framework.http;

import com.framework.routing.RouteRegistry;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Function;

public class Server {

    private static final int DEFAULT_PORT = 4321;
    private static final int DEFAULT_MAX_CONCURRENT_REQUESTS = 50;
    private static final int REQUEST_TIMEOUT_IN_SECONDS = 30;
    private static final long MAX_BODY_BYTES = 10_485_760; // 10 MiB

    private final int port;
    private final RouteRegistry registry = new RouteRegistry();
    private HttpServer httpServer;
    private Executor executor;
    private Semaphore concurrencyLimit;

    public Server() {
        this(DEFAULT_PORT, DEFAULT_MAX_CONCURRENT_REQUESTS);
    }

    public Server(int port) {
        this(port, DEFAULT_MAX_CONCURRENT_REQUESTS);
    }

    public Server(int port, int maxConcurrentRequests) {
        this.port = port;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
        this.concurrencyLimit = new Semaphore(maxConcurrentRequests, true);
    }

    // for custom async thread executors
    public void setExecutor(Executor executor) {
        this.executor = executor;
    }

    public void setConcurrencyLimit(int maxConcurrentRequests) {
        this.concurrencyLimit = new Semaphore(maxConcurrentRequests, true);
    }

    public void registerControllers(Class<?>... controllerClasses) {
        this.registry.register(controllerClasses);
    }

    public void setNotFoundHandler(Function<Request, Response> handler) {
        this.registry.setNotFoundHandler(handler);
    }

    public void setErrorHandler(BiFunction<Request, Exception, Response> handler) {
        this.registry.setErrorHandler(handler);
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(this.port), 0);

        if (this.executor != null) {
            server.setExecutor(this.executor);
        }

        server.createContext("/", this::handleExchange);

        server.start();
        System.out.println("Server started on http://localhost:" + this.port);

        this.httpServer = server;
    }

    // graceful shutdown
    public void stop(int delaySeconds) {
        if (this.httpServer != null) {
            this.httpServer.stop(delaySeconds);
        }
        if (this.executor instanceof ExecutorService service) {
            service.shutdown();
        }
    }

    private void handleExchange(HttpExchange exchange) throws IOException {
        try {
            if (!concurrencyLimit.tryAcquire(REQUEST_TIMEOUT_IN_SECONDS, TimeUnit.SECONDS)) {
                sendBusy(exchange);
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        try {
            dispatch(exchange);
        } catch (Exception e) {
            sendServerError(exchange, e);
        } finally {
            concurrencyLimit.release();
        }
    }

    // 503 busy request error
    private void sendBusy(HttpExchange exchange) throws IOException {
        byte[] bytes = "Server too busy, try again shortly.".getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(503, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // 500 server error
    private void sendServerError(HttpExchange exchange, Exception e) {
        try {
            String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();

            byte[] errorBytes = ("Server Error: " + message).getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(500, errorBytes.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(errorBytes);
            }
        } catch (Exception ignored) {}
    }

    private void dispatch(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        Map<String, String> headers = parseHeaders(exchange.getRequestHeaders());

        Map<String, String> cookies = parseInput(
            exchange.getRequestHeaders().getFirst("Cookie"),
            ";"
        );

        Map<String, String> queryParams = parseInput(exchange.getRequestURI().getQuery(), "&");

        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");

        String rawBody = readBody(exchange);
        if (rawBody == null) {
            return; // 413 already sent
        }

        // only form bodies get parsed as key/value params not JSON
        Map<String, String> bodyParams = Map.of();
        if (
            contentType != null &&
            contentType.toLowerCase().contains("application/x-www-form-urlencoded")
        ) {
            bodyParams = parseInput(rawBody, "&");
        }

        Request req = new Request(path, method, headers, cookies, null, queryParams, bodyParams);

        // keep raw JSON body
        if (contentType != null && contentType.toLowerCase().contains("application/json")) {
            req.setRawBody(rawBody);
        }

        Response res = registry.dispatch(req);

        writeResponse(exchange, res);
    }

    private String readBody(HttpExchange exchange) throws IOException {
        String lengthHeader = exchange.getRequestHeaders().getFirst("Content-Length");
        long contentLength = 0;

        if (lengthHeader != null) {
            try {
                contentLength = Long.parseLong(lengthHeader);
            } catch (NumberFormatException ignored) {
                contentLength = 0;
            }
        }

        if (contentLength > MAX_BODY_BYTES) {
            byte[] bytes = "Payload Too Large".getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");

            exchange.sendResponseHeaders(413, bytes.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
            return null;
        }

        InputStream inputStream = exchange.getRequestBody();
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }

    private void writeResponse(HttpExchange exchange, Response res) throws IOException {
        if (res.getHeaders() != null) {
            for (Map.Entry<String, String> header : res.getHeaders().entrySet()) {
                if (header.getKey().equals("Set-Cookie")) {
                    // Response merges multiple cookies with \n; fan them out here
                    for (String cookie : header.getValue().split("\n")) {
                        exchange.getResponseHeaders().add("Set-Cookie", cookie);
                    }
                } else {
                    exchange.getResponseHeaders().set(header.getKey(), header.getValue());
                }
            }
        }

        byte[] bodyBytes = res.getBody() != null ? res.getBody() : new byte[0];

        // HEAD: headers only, never a body
        if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(res.getStatusCode(), -1);
            return;
        }

        // -1 means (no body)
        exchange.sendResponseHeaders(
            res.getStatusCode(),
            bodyBytes.length == 0 ? -1 : bodyBytes.length
        );

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bodyBytes);
        }
    }

    private Map<String, String> parseInput(String rawString, String pairDelimiter) {
        return parseInput(rawString, pairDelimiter, "=");
    }

    private Map<String, String> parseInput(
        String rawString,
        String pairDelimiter,
        String keyValueSeparator
    ) {
        Map<String, String> output = new HashMap<>();

        if (rawString == null || rawString.isBlank()) {
            return output;
        }

        String[] brokenUpRawString = rawString.split(pairDelimiter);

        for (String pair : brokenUpRawString) {
            String[] brokenUpPair = pair.split(keyValueSeparator, 2);

            String key = URLDecoder.decode(brokenUpPair[0].trim(), StandardCharsets.UTF_8);
            String value =
                brokenUpPair.length > 1
                    ? URLDecoder.decode(brokenUpPair[1].trim(), StandardCharsets.UTF_8)
                    : "";

            if (!key.isBlank()) {
                output.put(key, value);
            }
        }

        return output;
    }

    private Map<String, String> parseHeaders(Map<String, List<String>> headers) {
        Map<String, String> output = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            output.put(entry.getKey(), String.join(", ", entry.getValue()));
        }

        return output;
    }
}
