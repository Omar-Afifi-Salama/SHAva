package com.framework.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.framework.annotations.data.Id;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class QueryTest {

    static class Post extends Model<Post> {

        @Id
        int id;
        String title;
        String author;
        int likes;

        public Post() {}

        Post(String title, String author, int likes) {
            this.title = title;
            this.author = author;
            this.likes = likes;
        }
    }

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        SQLiteDataSource ds = new SQLiteDataSource();
        ds.setUrl("jdbc:sqlite:" + tempDir.resolve("test.db"));

        Database db = new Database(ds);
        Model.use(db);
        new Schema(db).createTableIfNotExists("post", t -> {
            t.id();
            t.string("title");
            t.string("author");
            t.integer("likes");
        });

        new Post("graphs", "omar", 10).save();
        new Post("sorting", "omar", 3).save();
        new Post("threads", "george", 7).save();
    }

    @Test
    void whereFiltersRows() {
        List<Post> byOmar = Model.query(Post.class).where("author", "omar").get();

        assertEquals(2, byOmar.size());
    }

    @Test
    void orderByAndLimitWorkTogether() {
        List<Post> top = Model.query(Post.class)
            .orderByDesc("likes")
            .limit(2)
            .get();

        assertEquals("graphs", top.get(0).title);
        assertEquals("threads", top.get(1).title);
    }

    @Test
    void comparisonOperatorsFilter() {
        long popular = Model.query(Post.class).where("likes", ">", 5).count();

        assertEquals(2, popular);
    }

    @Test
    void whereInMatchesAnyOfTheValues() {
        List<Post> posts = Model.query(Post.class)
            .whereIn("title", List.of("graphs", "threads"))
            .get();

        assertEquals(2, posts.size());
    }

    @Test
    void emptyWhereInMatchesNothing() {
        assertFalse(Model.query(Post.class).whereIn("title", List.of()).exists());
    }

    @Test
    void countAndExistsReflectTheTable() {
        assertEquals(3, Model.query(Post.class).count());
        assertTrue(Model.query(Post.class).exists());
        assertFalse(Model.query(Post.class).where("author", "nobody").exists());
    }

    @Test
    void firstReturnsTheHighestRankedMatch() {
        Post best = Model.query(Post.class)
            .where("author", "omar")
            .orderByDesc("likes")
            .first()
            .orElseThrow();

        assertEquals("graphs", best.title);
    }

    @Test
    void bulkDeleteRemovesMatchingRows() {
        assertTrue(Model.query(Post.class).where("author", "omar").delete());
        assertEquals(1, Model.query(Post.class).count());
    }

    @Test
    void unknownOperatorsAreRejected() {
        assertThrows(
            DatabaseException.class,
            () -> Model.query(Post.class).where("likes", "BETWEEN", 1)
        );
    }

    @Test
    void unsafeColumnNamesAreRejected() {
        assertThrows(
            DatabaseException.class,
            () -> Model.query(Post.class).where("likes; DROP TABLE posts", 1).get()
        );
    }
}
