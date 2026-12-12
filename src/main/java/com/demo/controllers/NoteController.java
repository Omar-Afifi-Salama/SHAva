package com.demo.controllers;

import com.demo.auth.Session;
import com.demo.filters.AuthFilter;
import com.demo.filters.LoggingFilter;
import com.demo.models.Note;
import com.demo.models.User;
import com.framework.annotations.http.Controller;
import com.framework.annotations.http.Delete;
import com.framework.annotations.http.Get;
import com.framework.annotations.http.Post;
import com.framework.annotations.http.Use;
import com.framework.data.Mapper;
import com.framework.data.Mapper.BindException;
import com.framework.data.Model;
import com.framework.data.Query;
import com.framework.http.Request;
import com.framework.http.Response;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The notes app. Every route requires a logged-in user (class-level AuthFilter),
 * and every note is scoped to the logged-in user's id.
 */
@Controller("/notes")
@Use({ LoggingFilter.class, AuthFilter.class })
public class NoteController {

    @Get("/")
    public Response index(Request req) {
        int userId = Session.userId(req);
        List<Note> notes = Model.query(Note.class).where("userId", userId).orderByDesc("id").get();
        String username = Model.find(User.class, userId)
            .map(User::getUsername)
            .orElse("unknown");

        // the V in MVC: the page is views/notes.shava, the model is the context
        return Response.shava("notes.shava", Map.of("notes", notes, "user", username));
    }

    @Post("/")
    public Response create(Request req) {
        Note note;
        try {
            note = Mapper.bind(Note.class, req.getBodyParams());
        } catch (BindException e) {
            return Response.redirect("/notes"); // missing/blank required title
        }

        note.setTitle(note.getTitle().trim());
        if (note.getBody() != null) {
            note.setBody(note.getBody().trim());
        }
        // ownership and timestamps come from the server, never from the form
        note.setUserId(Session.userId(req));
        note.setCreatedAt(LocalDateTime.now().toString());
        note.save();

        return Response.redirect("/notes");
    }

    // JSON API: single note, owned by the logged-in user
    @Get("/:id")
    public Response show(Request req) {
        Optional<Note> note = ownedNote(req);
        if (note.isEmpty()) {
            return Response.error(404, "Note not found");
        }

        Note n = note.get();
        return Response.json(Map.of(
            "status", "success",
            "note", Map.of(
                "id", n.getId(),
                "title", n.getTitle(),
                "body", n.getBody() == null ? "" : n.getBody()
            )
        ));
    }

    // JSON API: delete via fetch() from app.js
    @Delete("/:id")
    public Response destroy(Request req) {
        boolean deleted = ownedNoteQuery(req).delete();
        if (!deleted) {
            return Response.error(404, "Note not found");
        }
        return Response.json(Map.of("status", "deleted"));
    }

    // --- Helpers ---

    private Query<Note> ownedNoteQuery(Request req) {
        int userId = Session.userId(req);
        int noteId = parseId(req.param("id")); // combined lookup: path -> query -> body

        return Model.query(Note.class).where("id", noteId).where("userId", userId);
    }

    private Optional<Note> ownedNote(Request req) {
        return ownedNoteQuery(req).first();
    }

    private int parseId(String rawId) {
        try {
            return Integer.parseInt(rawId);
        } catch (NumberFormatException e) {
            return -1; // never matches a real id
        }
    }
}
