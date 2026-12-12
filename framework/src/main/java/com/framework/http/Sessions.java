package com.framework.http;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// In-Memory Redis Sessions
public class Sessions {

    public static final String COOKIE_NAME = "session";

    private record SessionData(Map<String, Object> data, long createdAt) {}

    private static final Map<String, SessionData> STORE = new ConcurrentHashMap<>();

    private static final long DEFAULT_MAX_SESSION_AGE_IN_SECONDS = 604_800; // 7 days

    private Sessions() {}

    public static Session start() {
        String token = UUID.randomUUID().toString();

        Map<String, Object> data = new ConcurrentHashMap<>();

        STORE.put(token, new SessionData(data, System.currentTimeMillis()));

        return new Session(token, data);
    }

    public static Optional<Session> from(Request req) {
        String token = req.getCookie(COOKIE_NAME);

        if (token == null) {
            return Optional.empty();
        }

        SessionData entry = STORE.get(token);

        if (entry == null) {
            return Optional.empty();
        }

        if (isExpired(entry)) {
            STORE.remove(token, entry);
            return Optional.empty();
        }

        return Optional.of(new Session(token, entry.data()));
    }

    public static void destroy(Request req) {
        String token = req.getCookie(COOKIE_NAME);

        if (token != null) {
            STORE.remove(token);
        }
    }

    public static Response expire(Response res) {
        return res.setCookie(COOKIE_NAME, "", "Path=/; Max-Age=0");
    }

    private static boolean isExpired(SessionData entry) {
        return (
            System.currentTimeMillis() - entry.createdAt() >
            DEFAULT_MAX_SESSION_AGE_IN_SECONDS * 1000
        );
    }

    public static void sweep() {
        long now = System.currentTimeMillis();

        STORE.entrySet().removeIf(
            e -> now - e.getValue().createdAt() > DEFAULT_MAX_SESSION_AGE_IN_SECONDS * 1000
        );
    }

    public record Session(String token, Map<String, Object> data) {
        public String cookie() {
            return COOKIE_NAME + "=" + token + "; Path=/; HttpOnly; SameSite=Lax";
        }

        public Response attach(Response res) {
            return res.setCookie(COOKIE_NAME, token, "Path=/; HttpOnly; SameSite=Lax");
        }
    }
}
