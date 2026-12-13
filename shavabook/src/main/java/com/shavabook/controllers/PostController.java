package com.shavabook.controllers;

import com.shavabook.filters.AuthFilter;
import com.shavabook.models.Comment;
import com.shavabook.models.Post;
import com.shavabook.models.Vote;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Delete;
import com.framework.annotations.http.Use;
import com.framework.data.Mapper;
import com.framework.data.Mapper.BindException;
import com.framework.data.Model;
import com.framework.filters.Logging;
import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.http.Sessions;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Controller("/posts")
@Use({ Logging.class, AuthFilter.class })
public class PostController {

    @com.framework.annotations.http.Post("/:id/comments")
    public Response comment(Request req) {
        try {
            Comment comment = Mapper.bind(Comment.class, req.getBodyParams());
            comment.setUserId(userId(req));
            comment.setPostId(parseId(req.param("id")));
            comment.setCreatedAt(LocalDateTime.now().toString());
            comment.save();
        } catch (BindException e) {}
        return Response.redirect("/feed");
    }

    @com.framework.annotations.http.Post("/:id/vote")
    public Response vote(Request req) {
        Map<String, Object> body = req.jsonBody();
        if (body == null) {
            return Response.error(400, "JSON body required");
        }
        int value = "dislike".equals(body.get("vote")) ? -1 : 1;
        int userId = userId(req);
        int postId = parseId(req.param("id"));

        Optional<Vote> existing = Model.query(Vote.class)
            .where("postId", postId)
            .where("userId", userId)
            .first();

        if (existing.isEmpty()) {
            Vote vote = new Vote();
            vote.setUserId(userId);
            vote.setPostId(postId);
            vote.setValue(value);
            vote.save();
            return Response.json(Map.of("status", "voted", "value", value));
        }

        Vote vote = existing.get();
        if (vote.getValue() == value) {
            vote.delete();
            return Response.json(Map.of("status", "cleared"));
        }

        vote.setValue(value);
        vote.save();
        return Response.json(Map.of("status", "switched", "value", value));
    }

    @Delete("/:id")
    public Response destroy(Request req) {
        int postId = parseId(req.param("id"));
        Optional<Post> post = Model.query(Post.class)
            .where("id", postId)
            .where("userId", userId(req))
            .first();

        if (post.isEmpty()) {
            return Response.error(404, "Post not found");
        }

        Model.query(Comment.class).where("postId", postId).delete();
        Model.query(Vote.class).where("postId", postId).delete();
        post.get().delete();
        return Response.json(Map.of("status", "deleted"));
    }

    private int parseId(String rawId) {
        try {
            return Integer.parseInt(rawId);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private int userId(Request req) {
        return (Integer) Sessions.from(req).orElseThrow().data().get("userId");
    }
}
