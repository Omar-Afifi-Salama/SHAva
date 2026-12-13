package com.shavabook.controllers;

import com.shavabook.models.User;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Post;
import com.framework.annotations.http.Use;
import com.framework.data.Mapper;
import com.framework.data.Mapper.BindException;
import com.framework.data.Model;
import com.framework.filters.Logging;
import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.http.Sessions;
import com.framework.http.Sessions.Session;
import java.util.Map;
import java.util.Optional;

@Controller("/")
@Use(Logging.class)
public class AuthController {

    @Get("/login")
    public Response loginPage(Request req) {
        boolean hasError = "1".equals(req.getQueryParam("error"));
        return Response.shava("login.shava", Map.of("error", hasError));
    }

    @Post("/login")
    public Response login(Request req) {
        String username = req.getBodyParam("username");
        String password = req.getBodyParam("password");

        Optional<User> user = Model.query(User.class).where("username", username).first();

        if (user.isPresent() && user.get().getPassword().equals(password)) {
            Session session = Sessions.start();
            session.data().put("userId", user.get().getId());
            return session.attach(Response.redirect("/feed"));
        }

        return Response.redirect("/login?error=1");
    }

    @Post("/register")
    public Response register(Request req) {
        User user;
        try {
            user = Mapper.bind(User.class, req.getBodyParams());
        } catch (BindException e) {
            return Response.redirect("/login?error=1");
        }

        boolean taken = Model.query(User.class).where("username", user.getUsername()).exists();

        if (taken) {
            return Response.redirect("/login?error=1");
        }

        user.save();

        Session session = Sessions.start();
        session.data().put("userId", user.getId());
        return Response.redirect("/feed").setHeader("Set-Cookie", session.cookie());
    }

    @Post("/logout")
    public Response logout(Request req) {
        Sessions.destroy(req);
        return Sessions.expire(Response.redirect("/login"));
    }
}
