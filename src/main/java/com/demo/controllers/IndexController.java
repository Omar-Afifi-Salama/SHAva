package com.demo.controllers;

import com.demo.auth.Session;
import com.demo.utils.Logging;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Use;
import com.framework.http.Request;
import com.framework.http.Response;

@Controller("/")
@Use(Logging.class)
public class IndexController {

    @Get("/")
    public Response index(Request req) {
        if (Session.userId(req) != null) {
            return Response.redirect("/feed");
        }

        String html = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>SHAvaBook</title>
            <link rel="stylesheet" href="/css/style.css">
        </head>
        <body class="auth-body">
            <main class="auth-card">
                <h1 class="app-logo">SHAva<span>Book</span></h1>
                <p class="tagline">A tiny social feed running on the SHAva framework.</p>
                <a class="btn btn-primary" href="/login">Log in</a>
                <p class="hint">Demo users: omar / password123 &nbsp; george / password123</p>
            </main>
            <script src="/js/app.js"></script>
        </body>
        </html>
        """;

        return Response.html(html);
    }
}
