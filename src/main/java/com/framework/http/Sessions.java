package com.framework.http;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Framework-level, in-memory cookie sessions — the express-session
 * equivalent. Storage: session token -> arbitrary attribute map.
 * The token travels in a browser cookie; the data never leaves the server.
 *
 * Sessions are created via Sessions.start() (which returns the Session),
 * attached to responses with session.cookie(), and read back with
 * Sessions.from(req). Destroying is Sessions.destroy(req).
 */
public class Sessions {

    public static final String COOKIE_NAME = "session";

    private static final Map<String, Map<String, Object>> STORE = new ConcurrentHashMap<>();

    private Sessions() {}

    /**
     * Creates a fresh session. Attach it to a response with the returned
     * session's cookie() header value.
     */
    public static Session start() {
        String token = UUID.randomUUID().toString();
        Map<String, Object> data = new ConcurrentHashMap<>();
        STORE.put(token, data);
        return new Session(token, data);
    }

    /**
     * The request's session, or empty when the request carries no valid
     * session cookie.
     */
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

    /** The response header value that expires the session cookie. */
    public static String expiredCookie() {
        return COOKIE_NAME + "=; Path=/; Max-Age=0";
    }

    /**
     * One live session: the opaque token (for the cookie) and its data map.
     */
    public record Session(String token, Map<String, Object> data) {
        public String cookie() {
            return COOKIE_NAME + "=" + token + "; Path=/; HttpOnly";
        }
    }
}
