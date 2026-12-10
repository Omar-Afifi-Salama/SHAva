package com.demo.controllers;

import com.demo.models.User;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Post;
import com.framework.data.Model;
import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.http.Sessions;
import com.framework.http.Sessions.Session;
import java.util.Map;
import java.util.Optional;

/**
 * JSON API endpoints demonstrating the newer framework features:
 * JSON request bodies, framework sessions, and request attributes.
 * HTML pages live in the other controllers; this controller is API-only.
 */
@Controller("/api")
public class ApiController {

    @Get("/health")
    public Response health(Request req) {
        return Response.json("{\"status\": \"ok\"}");
    }

    // POST /api/login  body: {"username": "...", "password": "..."}
    @Post("/login")
    public Response login(Request req) {
        Map<String, Object> body = req.jsonBody();
        if (body == null) {
            return Response.error(400, "JSON body required");
        }

        String username = (String) body.get("username");
        String password = (String) body.get("password");

        Optional<User> user = Model.query(User.class)
            .where("username", username)
            .first();

        if (user.isEmpty() || !user.get().getPassword().equals(password)) {
            return Response.error(401, "Invalid credentials");
        }

        Session session = Sessions.start();
        session.data().put("userId", user.get().getId());

        return Response.json("{\"status\": \"logged in\", \"username\": \"" + username + "\"}")
            .setHeader("Set-Cookie", session.cookie());
    }

    @Get("/whoami")
    public Response whoami(Request req) {
        Optional<Session> session = Sessions.from(req);
        if (session.isEmpty()) {
            return Response.error(401, "Not logged in");
        }

        int userId = (int) session.get().data().get("userId");
        Optional<User> user = Model.find(User.class, userId);
        if (user.isEmpty()) {
            return Response.error(401, "Session references a deleted user");
        }

        return Response.json("{\"username\": \"" + user.get().getUsername() + "\"}");
    }

    @Post("/logout")
    public Response logout(Request req) {
        Sessions.destroy(req);
        return Response.json("{\"status\": \"logged out\"}")
            .setHeader("Set-Cookie", Sessions.expiredCookie());
    }
}
