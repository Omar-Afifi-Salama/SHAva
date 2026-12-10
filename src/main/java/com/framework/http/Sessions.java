package com.framework.http;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cookie sessions: token -> attribute map. Cookie helper included.
 */
public class Sessions {

    public static final String COOKIE_NAME = "session";

    private static final Map<String, Map<String, Object>> STORE = new ConcurrentHashMap<>();

    private Sessions() {}

    // creates a session; attach with session.cookie()
    public static Session start() {
        String token = UUID.randomUUID().toString();
        Map<String, Object> data = new ConcurrentHashMap<>();
        STORE.put(token, data);
        return new Session(token, data);
    }

    // request's session; empty without valid cookie
    public static Optional<Session> from(Request req) {
        String token = req.getCookie(COOKIE_NAME);
        if (token == null) {
            return Optional.empty();
        }
        Map<String, Object> data = STORE.get(token);
        if (data == null) {
            return Optional.empty(); // stale cookie (server restarted)
        }
        return Optional.of(new Session(token, data));
    }

    public static void destroy(Request req) {
        String token = req.getCookie(COOKIE_NAME);
        if (token != null) {
            STORE.remove(token);
        }
    }

    /** response header that expires the cookie */
    public static String expiredCookie() {
        return COOKIE_NAME + "=; Path=/; Max-Age=0";
    }

    // one session: token + data
    public record Session(String token, Map<String, Object> data) {
        public String cookie() {
            return COOKIE_NAME + "=" + token + "; Path=/; HttpOnly";
        }
    }
}
