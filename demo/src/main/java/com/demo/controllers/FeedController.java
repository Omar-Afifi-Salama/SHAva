package com.demo.controllers;

import com.demo.filters.AuthFilter;
import com.demo.models.Comment;
import com.demo.models.Post;
import com.demo.models.User;
import com.demo.models.Vote;
import com.demo.models.VoteTally;
import com.demo.util.Html;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Use;
import com.framework.data.Mapper;
import com.framework.data.Mapper.BindException;
import com.framework.data.Model;
import com.framework.filters.Logging;
import com.framework.http.Request;
import com.framework.http.Response;
import com.framework.http.Sessions;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The feed: list posts (with votes and comments), create a post.
 * The M is a set of models; the V is views/feed.shava — the controller
 * only builds view-model maps in between.
 */
@Controller("/feed")
@Use({ Logging.class, AuthFilter.class })
public class FeedController {

    // @Get("/")
    // public Response feed(Request req) {
    //     int userId = userId(req);
    //     List<Post> posts = Model.query(Post.class).orderByDesc("id").limit(20).get();

    //     return Response.shava("feed.shava", Map.of(
    //         "user", username(userId),
    //         "posts", postCards(posts, userId)
    //     ));
    // }

    @com.framework.annotations.http.Post("/")
    public Response create(Request req) {
        try {
            Post post = Mapper.bind(Post.class, req.getBodyParams()); // @Required body
            post.setUserId(userId(req)); // ownership from the session
            post.setCreatedAt(LocalDateTime.now().toString());
            post.save();
        } catch (BindException e) {
            // blank post: silently bounce back to the feed
        }
        return Response.redirect("/feed");
    }

    // --- View-model building (the bridge between models and .shava) ---

    private List<Map<String, Object>> postCards(List<Post> posts, int userId) {
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Post post : posts) {
            cards.add(postCard(post, userId));
        }
        return cards;
    }

    private Map<String, Object> postCard(Post post, int userId) {
        List<Map<String, Object>> commentCards = new ArrayList<>();
        List<Comment> comments = Model.query(Comment.class)
            .where("postId", post.getId())
            .orderBy("id")
            .get();
        for (Comment comment : comments) {
            commentCards.add(
                Map.of(
                    "author",
                    username(comment.getUserId()),
                    "body",
                    comment.getBody() == null ? "" : comment.getBody()
                )
            );
        }

        Map<String, Object> card = new HashMap<>();
        card.put("id", post.getId());
        card.put("author", username(post.getUserId()));
        card.put("body", post.getBody() == null ? "" : post.getBody());
        card.put("time", Html.formatDate(post.getCreatedAt()));
        card.put("likes", tallyFor(post.getId()).likes());
        card.put("dislikes", tallyFor(post.getId()).dislikes());
        card.put("comments", commentCards);
        card.put("commentCount", commentCards.size());
        card.put("commentAction", "/posts/" + post.getId() + "/comments");
        card.put("myVote", myVote(post.getId(), userId));
        card.put("mine", post.getUserId() == userId);
        return card;
    }

    /** Raw SQL + RowMapper lambda: the escape hatch below the ORM.
     *  Note: raw SQL uses physical column names (snake_case) — no magic here. */
    private VoteTally tallyFor(int postId) {
        List<VoteTally> rows = Model.db().query(
            "SELECT post_id, " +
                "SUM(CASE WHEN value = 1 THEN 1 ELSE 0 END), " +
                "SUM(CASE WHEN value = -1 THEN 1 ELSE 0 END) " +
                "FROM votes WHERE post_id = ? GROUP BY post_id",
            rs -> new VoteTally(rs.getInt(1), rs.getInt(2), rs.getInt(3)),
            postId
        );
        return rows.isEmpty() ? new VoteTally(postId, 0, 0) : rows.get(0);
    }

    private String myVote(int postId, int userId) {
        Optional<Vote> vote = Model.query(Vote.class)
            .where("postId", postId)
            .where("userId", userId)
            .first();
        if (vote.isEmpty()) return "";
        return vote.get().getValue() == 1 ? "like" : "dislike";
    }

    private String username(int userId) {
        return Model.find(User.class, userId).map(User::getUsername).orElse("unknown");
    }

    /** The logged-in user's id (guaranteed present: AuthFilter guards every route). */
    private int userId(Request req) {
        return (Integer) Sessions.from(req).orElseThrow().data().get("userId");
    }
}
