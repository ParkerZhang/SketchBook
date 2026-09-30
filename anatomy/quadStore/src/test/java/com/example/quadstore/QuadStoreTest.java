package com.example.quadstore;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuadStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void addsDeduplicatesAndQueriesAcrossAllDimensions() {
        QuadStore store = new QuadStore();
        store.batchAdd(List.of(
                quad("LeBron", "plays_for", "Lakers", "2023"),
                quad("LeBron", "scored", "30", "2023"),
                quad("Curry", "plays_for", "Warriors", "2023"),
                quad("LeBron", "plays_for", "Cavaliers", "2018"),
                quad("LeBron", "plays_for", "Lakers", "2023")));

        assertEquals(4, store.size());
        assertEquals(3, store.query("LeBron", null, null, null).size());
        assertEquals(3, store.query(null, "plays_for", null, null).size());
        assertEquals(1, store.query(null, null, "Lakers", null).size());
        assertEquals(3, store.query(null, null, null, "2023").size());
        assertEquals(2, store.query("LeBron", null, null, "2023").size());
        assertEquals(1, store.query("LeBron", "plays_for", "Lakers", "2023").size());
        assertTrue(store.query("missing", null, null, null).isEmpty());
    }

    @Test
    void removeUpdateAndClearKeepAllIndexesConsistent() {
        QuadStore store = new QuadStore();
        store.add("S1", "P1", "O1", "C1");
        store.query("S1", null, null, null);
        store.update("S1", "P1", "O1", "NEW_O1", "C1");

        assertEquals(List.of(quad("S1", "P1", "NEW_O1", "C1")),
                store.query("S1", null, null, null));
        store.remove("S1", "P1", "NEW_O1", "C1");
        store.remove("unknown", "P1", "O1", "C1");
        assertTrue(store.isEmpty());

        store.add("S", "P", "O", "C");
        store.clear();
        assertTrue(store.query().isEmpty());
        assertEquals(0, store.size());
    }

    @Test
    void batchRemoveAndCacheInvalidationWork() {
        QuadStore store = new QuadStore();
        QuadStore.Quad first = quad("A", "p", "x", "c");
        QuadStore.Quad second = quad("B", "p", "y", "c");
        store.batchAdd(List.of(first, second));
        assertEquals(2, store.query(null, "p", null, null).size());

        store.batchRemove(List.of(first, quad("missing", "p", "z", "c")));
        assertEquals(List.of(second), store.query(null, "p", null, null));
        assertFalse(store.isEmpty());
    }

    @Test
    void batchMutationFailureDoesNotLeaveCachedQueriesStale() {
        QuadStore store = new QuadStore();
        store.add("A", "p", "x", "c");
        assertEquals(1, store.query().size());

        List<QuadStore.Quad> batch = new ArrayList<>();
        batch.add(quad("B", "p", "y", "c"));
        batch.add(null);
        assertThrows(NullPointerException.class, () -> store.batchAdd(batch));
        assertEquals(2, store.query().size());
    }

    @Test
    void savesAndStreamsJsonlIncludingEscapedStrings() throws IOException {
        QuadStore store = new QuadStore();
        store.batchAdd(List.of(
                quad("subject\nwith newline", "predicate", "quote: \"", "context\\"),
                quad("second", "p", "o", "c")));
        Path file = temporaryDirectory.resolve("quads.jsonl");
        store.saveToFile(file);
        assertEquals(2, Files.readAllLines(file).size());
        assertEquals(store.query(), QuadStore.loadFromFile(file).query());
    }

    @Test
    void loadsLegacyJsonArraysAndMissingFiles() throws IOException {
        Path legacyFile = temporaryDirectory.resolve("legacy.json");
        Files.writeString(legacyFile, """
                [
                  ["S1", "P1", "O1", "C1"],
                  ["S2", "P2", "O2", "C2"]
                ]
                """);
        assertEquals(2, QuadStore.loadFromFile(legacyFile).size());
        assertTrue(QuadStore.loadFromFile(temporaryDirectory.resolve("missing.jsonl")).isEmpty());
    }

    private static QuadStore.Quad quad(String subject, String predicate, String object, String context) {
        return new QuadStore.Quad(subject, predicate, object, context);
    }
}
