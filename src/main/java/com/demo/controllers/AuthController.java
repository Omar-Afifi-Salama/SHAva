package com.demo.controllers;

import com.demo.models.User;
import com.framework.filters.Logging;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Post;
import com.framework.annotations.http.Use;
import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.http.Sessions;
import com.framework.http.Sessions.Session;
import com.framework.data.Mapper;
import com.framework.data.Mapper.BindException;
import com.framework.data.Model;
import java.util.Optional;

/**
 * Login, registration and logout. Demo app only: passwords are
 * stored and compared as plain text, so do not copy this pattern.
 */
@Controller("/")
@Use(Logging.class)
public class AuthController {

    @Get("/login")
    public Response loginPage(Request req) {
        boolean hasError = "1".equals(req.getQueryParam("error"));

        String html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>Login - SHAvaBook</title>
            <link rel="stylesheet" href="/css/style.css">
        </head>
        <body class="auth-body">
            <main class="auth-card">
                <h1 class="app-logo">SHAva<span>Book</span></h1>

                %s

                <h2>Log in</h2>
                <form method="POST" action="/login" class="stack">
                    <input type="text" name="username" placeholder="Username" required autofocus>
                    <input type="password" name="password" placeholder="Password" required>
                    <button type="submit" class="btn btn-primary">Log in</button>
                </form>

                <h2>Or create an account</h2>
                <form method="POST" action="/register" class="stack">
                    <input type="text" name="username" placeholder="Username" required>
                    <input type="password" name="password" placeholder="Password" required>
                    <button type="submit" class="btn btn-secondary">Sign up</button>
                </form>
            </main>
            <script src="/js/app.js"></script>
        </body>
        </html>
        """.formatted(hasError ? "<p class='banner banner-error'>Wrong username or password.</p>" : "");

        return Response.html(html);
    }

    @Post("/login")
    public Response login(Request req) {
        String username = req.getBodyParam("username");
        String password = req.getBodyParam("password");

        Optional<User> user = Model.query(User.class)
            .where("username", username)
            .first();

        if (user.isPresent() && user.get().getPassword().equals(password)) {
            Session session = Sessions.start();
            session.data().put("userId", user.get().getId());
            return Response.redirect("/feed")
                .setHeader("Set-Cookie", session.cookie());
        }

        return Response.redirect("/login?error=1");
    }

    @Post("/register")
    public Response register(Request req) {
        User user;
        try {
            user = Mapper.bind(User.class, req.getBodyParams());
        } catch (BindException e) {
            return Response.redirect("/login?error=1"); // missing username/password
        }

        boolean taken = Model.query(User.class)
            .where("username", user.getUsername())
            .exists();

        if (taken) {
            return Response.redirect("/login?error=1");
        }

        user.save();

        Session session = Sessions.start();
        session.data().put("userId", user.getId());
        return Response.redirect("/feed")
            .setHeader("Set-Cookie", session.cookie());
    }

    @Post("/logout")
    public Response logout(Request req) {
        Sessions.destroy(req);
        return Response.redirect("/login")
            .setHeader("Set-Cookie", Sessions.expiredCookie());
    }
}
