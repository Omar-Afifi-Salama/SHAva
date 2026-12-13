package com.demo.controllers;

import com.demo.models.Comment;
import com.demo.models.Post;
import com.demo.models.User;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Use;
import com.framework.data.Model;
import com.framework.filters.Logging;
import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.http.Sessions;
import java.util.Map;

@Controller("/")
@Use(Logging.class)
public class IndexController {

    @Get("/")
    public Response index(Request req) {
        if (Sessions.from(req).isPresent()) {
            return Response.redirect("/feed");
        }

        // the M feeds the V: counts from the model layer become template globals
        // (count() is a Java long; the template's int is Integer, so narrow here)
        return Response.shava("welcome.shava", Map.of(
            "users", (int) Model.query(User.class).count(),
            "posts", (int) Model.query(Post.class).count(),
            "comments", (int) Model.query(Comment.class).count()
        ));
    }
}
