package com.shavabook.controllers;

import com.shavabook.filters.AuthFilter;
import com.shavabook.models.Comment;
import com.shavabook.models.Post;
import com.shavabook.models.User;
import com.shavabook.models.Vote;
import com.shavabook.models.VoteTally;
import com.shavabook.util.Html;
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

@Controller("/feed")
@Use({ Logging.class, AuthFilter.class })
public class FeedController {

    @Get("/")
    public Response feed(Request req) {
        int userId = userId(req);
        List<Post> posts = Model.query(Post.class).orderByDesc("id").limit(20).get();

        StringBuilder cards = new StringBuilder();
        for (Post post : posts) {
            cards.append(postCardHtml(postCard(post, userId)));
        }

        String page = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>SHAvaBook</title>
                <link rel="stylesheet" href="/css/style.css">
            </head>
            <body>
                <header class="topbar">
                    <span class="app-logo">SHAva<span class="logo-sub">Book</span></span>
                    <div class="topbar-user">
                        <span>%s</span>
                        <form method="POST" action="/logout">
                            <button type="submit" class="btn btn-ghost">Log out</button>
                        </form>
                    </div>
                </header>

                <main class="container">
                    <section class="panel">
                        <h2>What's on your mind?</h2>
                        <form method="POST" action="/feed" class="stack">
                            <textarea name="body" rows="3" placeholder="Share something..." required></textarea>
                            <button class="btn btn-primary">Post</button>
                        </form>
                    </section>

                    %s

                    %s
                </main>
                <script src="/js/app.js"></script>
            </body>
            </html>
            """.formatted(
                Html.escape(username(userId)),
                cards.toString(),
                posts.isEmpty() ? "<p class='empty-state'>No posts yet. Be the first!</p>" : ""
            );

        return Response.html(page);
    }

    @com.framework.annotations.http.Post("/")
    public Response create(Request req) {
        try {
            Post post = Mapper.bind(Post.class, req.getBodyParams());
            post.setUserId(userId(req));
            post.setCreatedAt(LocalDateTime.now().toString());
            post.save();
        } catch (BindException e) {}
        return Response.redirect("/feed");
    }

    @SuppressWarnings("unchecked")
    private String postCardHtml(Map<String, Object> card) {
        String id = String.valueOf(card.get("id"));
        String deleteButton = (Boolean) card.get("mine")
            ? "<button class=\"btn btn-danger post-delete\" data-id=\"" + id + "\">Delete</button>"
            : "";

        StringBuilder commentHtml = new StringBuilder();
        for (Map<String, Object> comment : (List<Map<String, Object>>) card.get("comments")) {
            commentHtml.append("""
                <div class="comment">
                    <span class="comment-author">%s</span>
                    <p class="comment-body">%s</p>
                </div>
                """.formatted(
                    Html.escape((String) comment.get("author")),
                    Html.escape((String) comment.get("body"))
                ));
        }

        return """
            <article class="post-card" data-id="%s">
                <header class="post-head">
                    <span class="post-author">%s</span>
                    <time class="post-time">%s</time>
                </header>
                <p class="post-body">%s</p>
                <footer class="post-actions">
                    <button class="vote like" data-id="%s">Like %s</button>
                    <button class="vote dislike" data-id="%s">Dislike %s</button>
                    <span class="post-meta">%s comments</span>
                    %s
                </footer>
                <div class="comments">
                    %s
                    <form method="POST" action="%s" class="stack">
                        <input type="text" name="body" placeholder="Write a comment..." required>
                        <button class="btn btn-secondary">Comment</button>
                    </form>
                </div>
            </article>
            """.formatted(
                id,
                Html.escape((String) card.get("author")),
                Html.escape((String) card.get("time")),
                Html.escape((String) card.get("body")),
                id, card.get("likes"),
                id, card.get("dislikes"),
                card.get("commentCount"),
                deleteButton,
                commentHtml.toString(),
                card.get("commentAction")
            );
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

    private int userId(Request req) {
        return (Integer) Sessions.from(req).orElseThrow().data().get("userId");
    }
}
