package io.github.bpickering2108.remindme.core.notebook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.Reporter;
import io.github.bpickering2108.remindme.core.model.Note;
import io.github.bpickering2108.remindme.core.model.WorldData;
import io.github.bpickering2108.remindme.core.storage.LoadResult;
import io.github.bpickering2108.remindme.core.storage.WorldStore;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NotebookSessionTest {

    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");
    private static final String WORLD_A = "sp-World%20A";
    private static final String WORLD_B = "mp-example.com";

    @TempDir
    Path dir;

    private WorldStore store;
    private NotebookSession session;

    @BeforeEach
    void setUp() {
        store = new WorldStore(dir, Reporter.NONE);
        session = new NotebookSession(store, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @AfterEach
    void tearDown() {
        store.close();
    }

    private void addNote(String text) {
        session.update(data -> Notebook.add(data, text, session.now()));
    }

    @Test
    void closedSessionIsEmptyAndRefusesEdits() {
        assertFalse(session.isOpen());
        assertFalse(session.canEdit());
        assertNull(session.key());
        assertEquals(WorldData.empty(), session.data());
        assertFalse(session.update(data -> Notebook.add(data, "lost", NOW)));
        assertEquals(WorldData.empty(), session.data());
    }

    @Test
    void openingANewWorldStartsEmptyAndEditable() {
        session.open(WORLD_A);
        assertTrue(session.isOpen());
        assertTrue(session.canEdit());
        assertEquals(WORLD_A, session.key());
        assertEquals(LoadResult.Status.NEW, session.status());
        assertTrue(session.data().notes().isEmpty());
    }

    @Test
    void notesSurviveLeavingAndRejoining() {
        session.open(WORLD_A);
        addNote("remember the reactor");
        session.update(data -> Notebook.setGoal(data, "Finish the castle"));
        session.close();
        assertTrue(Files.exists(store.fileFor(WORLD_A)));

        NotebookSession restarted = new NotebookSession(store);
        restarted.open(WORLD_A);
        assertEquals(LoadResult.Status.LOADED, restarted.status());
        assertEquals("Finish the castle", restarted.data().goal());
        Note note = Notebook.ordered(restarted.data()).get(0);
        assertEquals("remember the reactor", note.text());
        assertEquals(NOW, note.createdAt());
    }

    @Test
    void worldsAreKeptApart() {
        session.open(WORLD_A);
        addNote("note in A");
        session.open(WORLD_B);
        assertTrue(session.data().notes().isEmpty());
        addNote("note in B");
        session.open(WORLD_A);
        assertEquals(List.of("note in A"), Notebook.ordered(session.data()).stream().map(Note::text).toList());
    }

    @Test
    void worldIsNewOnlyOnFirstJoin() {
        session.open(WORLD_A);
        assertTrue(session.isNewWorld());
        session.close();
        assertTrue(Files.exists(store.fileFor(WORLD_A)), "joining a new world records it, even with no notes");
        assertFalse(session.isNewWorld());

        session.open(WORLD_A);
        assertFalse(session.isNewWorld());
        assertEquals(LoadResult.Status.LOADED, session.status());
    }

    @Test
    void unchangedUpdateDoesNotWrite() throws IOException {
        session.open(WORLD_A);
        session.close();
        long sizeBefore = Files.size(store.fileFor(WORLD_A));
        Files.writeString(store.fileFor(WORLD_A), "{\"goal\": \"hand edited\"}", StandardCharsets.UTF_8);

        session.open(WORLD_A);
        assertTrue(session.update(data -> data));
        assertTrue(session.update(data -> Notebook.add(data, "   ", NOW)));
        session.close();
        assertEquals("{\"goal\": \"hand edited\"}", Files.readString(store.fileFor(WORLD_A), StandardCharsets.UTF_8));
        assertTrue(sizeBefore > 0);
    }

    @Test
    void fileFromNewerVersionIsReadOnly() throws IOException {
        String future = "{\"schemaVersion\": 999, \"goal\": \"from the future\"}";
        Files.writeString(store.fileFor(WORLD_A), future, StandardCharsets.UTF_8);

        session.open(WORLD_A);
        assertTrue(session.isOpen());
        assertFalse(session.canEdit());
        assertFalse(session.isNewWorld());
        assertEquals(LoadResult.Status.FUTURE_VERSION, session.status());
        assertFalse(session.update(data -> Notebook.add(data, "would overwrite", NOW)));
        session.close();
        assertEquals(future, Files.readString(store.fileFor(WORLD_A), StandardCharsets.UTF_8));
    }
}
