package com.framework.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class RouteTest {

    Route userRoute() {
        return new Route(
            "GET",
            Pattern.compile("/users/([^/]+)"),
            List.of("id"),
            null,
            null,
            List.of()
        );
    }

    @Test
    void matchesPathsThatFollowThePattern() {
        Route route = userRoute();

        assertTrue(route.matchesPath("/users/42"));
        assertFalse(route.matchesPath("/users/42/posts"));
        assertFalse(route.matchesPath("/users"));
    }

    @Test
    void headRequestsAreHandledByGetRoutes() {
        Route route = userRoute();

        assertTrue(route.matchesMethod("GET"));
        assertTrue(route.matchesMethod("head"));
        assertFalse(route.matchesMethod("POST"));
    }

    @Test
    void methodAndPathMustBothMatch() {
        Route route = userRoute();

        assertTrue(route.matches("GET", "/users/42"));
        assertFalse(route.matches("DELETE", "/users/42"));
        assertFalse(route.matches("GET", "/posts/42"));
    }

    @Test
    void extractsNamedPathParams() {
        Route route = userRoute();
        Map<String, String> params = route.extractPathParams("/users/42");

        assertEquals("42", params.get("id"));
    }

    @Test
    void lowercasesTheHttpMethod() {
        Route route = new Route(
            "post",
            Pattern.compile("/users"),
            List.of(),
            null,
            null,
            List.of()
        );

        assertEquals("POST", route.getHttpMethod());
    }
}
