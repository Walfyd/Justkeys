package com.walfyd.justkeys.justkeys;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileStoreTest {
    @TempDir Path root;
    Path dir;
    ProfileStore store;

    @BeforeEach
    void setUp() {
        dir = root.resolve("profiles");
        store = new ProfileStore(dir);
    }

    private KeybindProfile profile(String name) {
        KeybindProfile p = new KeybindProfile(name);
        p.bindings.put("key.jump", "key.keyboard.space");
        p.switchKey = "key.keyboard.f7";
        return p;
    }

    @Test
    void listOnMissingDirectoryIsEmpty() throws IOException {
        assertTrue(store.list().isEmpty());
    }

    @Test
    void roundTripPreservesAllFields() throws IOException {
        store.save(profile("Main"));
        KeybindProfile loaded = store.load("Main").orElseThrow();
        assertEquals("Main", loaded.name);
        assertEquals("key.keyboard.space", loaded.bindings.get("key.jump"));
        assertEquals("key.keyboard.f7", loaded.switchKey);
        assertEquals(List.of("Main"), store.list());
    }

    @Test
    void loadMissingIsEmpty() throws IOException {
        assertEquals(Optional.empty(), store.load("Nope"));
    }

    @Test
    void corruptJsonThrowsAndFileIsLeftUntouched() throws IOException {
        Files.createDirectories(dir);
        Path file = dir.resolve("Bad.json");
        Files.writeString(file, "{ not json", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> store.load("Bad"));
        assertEquals("{ not json", Files.readString(file));
    }

    @Test
    void emptyFileIsReportedAsCorrupt() throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("Empty.json"), "");
        assertThrows(IOException.class, () -> store.load("Empty"));
    }

    @Test
    void missingFieldsAreRepaired() throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("Sparse.json"), "{}");
        KeybindProfile p = store.load("Sparse").orElseThrow();
        assertEquals("Sparse", p.name);
        assertNotNull(p.bindings);
        assertNull(p.switchKey);
    }

    @Test
    void pathTraversalNamesAreRejectedAndNothingEscapes() {
        assertThrows(IOException.class, () -> store.save(profile("../escape")));
        assertThrows(IOException.class, () -> store.delete("../escape"));
        assertThrows(IOException.class, () -> store.rename("a", "../escape"));
        assertFalse(Files.exists(root.resolve("escape.json")));
        assertEquals(Optional.empty(), assertDoesNotThrowLoad("../escape"));
    }

    private Optional<KeybindProfile> assertDoesNotThrowLoad(String name) {
        try { return store.load(name); } catch (IOException e) { throw new AssertionError(e); }
    }

    @Test
    void saveReplacesAtomicallyAndLeavesNoTempFiles() throws IOException {
        store.save(profile("Main"));
        KeybindProfile changed = profile("Main");
        changed.bindings.put("key.attack", "key.mouse.left");
        store.save(changed);
        assertEquals(2, store.load("Main").orElseThrow().bindings.size());
        try (var files = Files.list(dir)) {
            assertEquals(List.of("Main.json"), files.map(f -> f.getFileName().toString()).toList());
        }
    }

    @Test
    void renameMovesProfileAndKeepsContent() throws IOException {
        store.save(profile("Old"));
        store.rename("Old", "New");
        assertEquals(List.of("New"), store.list());
        KeybindProfile p = store.load("New").orElseThrow();
        assertEquals("New", p.name);
        assertEquals("key.keyboard.f7", p.switchKey);
    }

    @Test
    void renameOntoExistingNameIsRefusedAndNothingIsLost() throws IOException {
        store.save(profile("A"));
        store.save(profile("B"));
        assertThrows(IOException.class, () -> store.rename("A", "B"));
        assertThrows(IOException.class, () -> store.rename("A", "b"));
        assertEquals(List.of("A", "B"), store.list());
    }

    @Test
    void renameOfMissingProfileFails() {
        assertThrows(IOException.class, () -> store.rename("Ghost", "Other"));
    }

    @Test
    void deleteRemovesOnlyTheNamedProfile() throws IOException {
        store.save(profile("A"));
        store.save(profile("B"));
        store.delete("A");
        store.delete("A"); // deleting twice is harmless
        assertEquals(List.of("B"), store.list());
    }

    @Test
    void listIgnoresTempFilesOtherExtensionsAndInvalidNames() throws IOException {
        store.save(profile("A"));
        Files.writeString(dir.resolve(".A.json.tmp"), "x");
        Files.writeString(dir.resolve("notes.txt"), "x");
        Files.writeString(dir.resolve("CON.json"), "{}");
        assertEquals(List.of("A"), store.list());
    }

    @Test
    void activeProfileStateRoundTripsAndToleratesGarbage() throws IOException {
        Path state = root.resolve("state.json");
        assertEquals(Optional.empty(), ProfileStore.readActive(state));
        ProfileStore.writeActive(state, "Survival");
        assertEquals(Optional.of("Survival"), ProfileStore.readActive(state));
        Files.writeString(state, "garbage{");
        assertEquals(Optional.empty(), ProfileStore.readActive(state));
    }
}
