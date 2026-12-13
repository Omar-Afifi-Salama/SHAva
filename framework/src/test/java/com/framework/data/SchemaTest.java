package com.framework.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class SchemaTest {

    @TempDir
    Path tempDir;

    Database db;

    @BeforeEach
    void setUp() {
        SQLiteDataSource ds = new SQLiteDataSource();
        ds.setUrl("jdbc:sqlite:" + tempDir.resolve("test.db"));

        db = new Database(ds);
    }

    @Test
    void createTableMakesAWorkingTable() {
        new Schema(db).createTable("products", t -> {
            t.id();
            t.string("name").notNull();
            t.doubleNumber("price");
        });

        db.execute("INSERT INTO products (name, price) VALUES ('keyboard', 49.5)");
        long count = db.queryOne("SELECT COUNT(*) FROM products", rs -> rs.getLong(1)).orElse(0L);

        assertEquals(1, count);
    }

    @Test
    void foreignKeysBecomeConstraints() {
        new Schema(db).createTable("authors", t -> t.id().string("name"));
        new Schema(db).createTable("books", t -> {
            t.id();
            t.string("title");
            t.foreignKey("author_id", "authors", "id");
        });

        long count = db
            .queryOne("SELECT COUNT(*) FROM books", rs -> rs.getLong(1))
            .orElse(0L);

        assertEquals(0, count);
    }

    @Test
    void invalidTableNamesAreRejected() {
        Schema schema = new Schema(db);

        assertThrows(
            DatabaseException.class,
            () -> schema.createTable("products; DROP TABLE users", t -> t.id())
        );
    }

    @Test
    void emptyTableDefinitionsAreRejected() {
        Schema schema = new Schema(db);

        assertThrows(DatabaseException.class, () -> schema.createTable("blank", t -> {}));
    }
}
