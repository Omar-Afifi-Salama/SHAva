package com.framework.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.framework.annotations.data.Id;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

class DatabaseTest {

    static class Note extends Model<Note> implements SaveHook {

        @Id
        int id;
        String title;
        int views;

        transient boolean beforeSaveRan;

        public Note() {}

        Note(String title) {
            this.title = title;
        }

        public void beforeSave() {
            beforeSaveRan = true;
        }

        public void afterSave() {
            views = 1;
        }
    }

    @TempDir
    Path tempDir;

    Database db;

    @BeforeEach
    void setUp() {
        SQLiteDataSource ds = new SQLiteDataSource();
        ds.setUrl("jdbc:sqlite:" + tempDir.resolve("test.db"));

        db = new Database(ds);
        Model.use(db);

        new Schema(db).createTableIfNotExists("note", t -> {
            t.id();
            t.string("title");
            t.integer("views");
        });
    }

    @Test
    void saveInsertsAndWritesBackTheGeneratedId() {
        Note note = new Note("first post");
        note.save();

        assertEquals(1, note.id);
    }

    @Test
    void saveThenUpdateKeepsTheSameRow() {
        Note note = new Note("draft");
        note.save();
        int id = note.id;

        note.title = "published";
        note.save();

        assertEquals(id, note.id);
        assertEquals(1, Model.query(Note.class).count());
        assertEquals("published", Model.find(Note.class, id).orElseThrow().title);
    }

    @Test
    void findReturnsEmptyForUnknownIds() {
        assertTrue(Model.find(Note.class, 99).isEmpty());
    }

    @Test
    void deleteRemovesTheRow() {
        Note note = new Note("temp");
        note.save();

        assertTrue(note.delete());
        assertFalse(Model.query(Note.class).exists());
    }

    @Test
    void saveHooksRunAroundPersisting() {
        Note note = new Note("hooks");
        note.save();

        assertTrue(note.beforeSaveRan);
        assertEquals(1, note.views);
    }

    @Test
    void usingTheModelLayerWithoutADatabaseFailsFast() {
        Model.use(null);

        assertThrows(DatabaseException.class, () -> Model.query(Note.class));
        Model.use(db);
    }
}
