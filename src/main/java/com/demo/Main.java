package com.demo;

import com.demo.controllers.ApiController;
import com.demo.controllers.AuthController;
import com.demo.controllers.FeedController;
import com.demo.controllers.IndexController;
import com.demo.controllers.PostController;
import com.demo.models.Comment;
import com.demo.models.Post;
import com.demo.models.User;
import com.demo.models.Vote;
import com.framework.data.Database;
import com.framework.data.Model;
import com.framework.data.Schema;
import com.framework.http.Server;
import org.sqlite.SQLiteDataSource;
import java.time.LocalDateTime;

public class Main {

    public static void main(String[] args) {
        try {
            Database db = createDatabase();
            Model.use(db);
            createTables(db);
            seedDemoContent();

            Server server = new Server(3000);

            server.registerControllers(IndexController.class);
            server.registerControllers(AuthController.class);
            server.registerControllers(FeedController.class);
            server.registerControllers(PostController.class);
            server.registerControllers(ApiController.class);

            server.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Database createDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:shava.db"); // file created next to pom.xml
        return new Database(dataSource);
    }

    private static void createTables(Database db) {
        Schema schema = new Schema(db);

        schema.createTableIfNotExists("users", t -> {
            t.id();
            t.string("username").notNull().unique();
            t.string("password").notNull();
        });

        schema.createTableIfNotExists("posts", t -> {
            t.id();
            t.integer("userId").notNull();
            t.text("body").notNull();
            t.timestamp("createdAt");
        });

        schema.createTableIfNotExists("comments", t -> {
            t.id();
            t.integer("userId").notNull();
            t.integer("postId").notNull();
            t.text("body").notNull();
            t.timestamp("createdAt");
        });

        schema.createTableIfNotExists("votes", t -> {
            t.id();
            t.integer("userId").notNull();
            t.integer("postId").notNull();
            t.integer("value").notNull(); // +1 like, -1 dislike
        });
    }

    /** A lively feed out of the box: two users, posts, comments and votes. */
    private static void seedDemoContent() {
        if (Model.query(User.class).where("username", "omar").exists()) return;

        User omar = new User("omar", "password123");
        omar.save();
        User george = new User("george", "password123");
        george.save();

        Post framework = post(omar, "SHAva 0.1 is out: annotation routes, a mini-ORM, and a .shava template language.");
        Post templates = post(george, "Loving the .shava templates. Feels like React, but it is just Java.");
        Post sql = post(omar, "Raw SQL when you need it, ORM when you don't. Best of both worlds.");

        comment(george, framework, "Congrats! The all-at-once error reports are genius.");
        comment(omar, templates, "Wait until you see the static build tool.");

        vote(george, framework, 1);
        vote(omar, templates, 1);
        vote(george, sql, -1);
        vote(omar, sql, -1);

        System.out.println("Seeded demo users: omar / password123, george / password123");
    }

    private static Post post(User author, String body) {
        Post post = new Post();
        post.setUserId(author.getId());
        post.setBody(body);
        post.setCreatedAt(LocalDateTime.now().toString());
        post.save();
        return post;
    }

    private static void comment(User author, Post post, String body) {
        Comment comment = new Comment();
        comment.setUserId(author.getId());
        comment.setPostId(post.getId());
        comment.setBody(body);
        comment.setCreatedAt(LocalDateTime.now().toString());
        comment.save();
    }

    private static void vote(User user, Post post, int value) {
        Vote vote = new Vote();
        vote.setUserId(user.getId());
        vote.setPostId(post.getId());
        vote.setValue(value);
        vote.save();
    }
}
