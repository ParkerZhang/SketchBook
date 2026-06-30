package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersonFileWatcherTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsPersonFromCsvFileInDataFolder() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        Files.writeString(dataDir.resolve("people.csv"),
            "Name,Age\nAlice,28\nBob,35\n");

        var watcher = new PersonFileWatcher(dataDir.toString(), archiveDir.toString());
        var persons = watcher.processAll();

        assertEquals(2, persons.size());
        assertEquals("Alice", persons.get(0).getName());
        assertEquals(28, persons.get(0).getAge());
        assertEquals("Bob", persons.get(1).getName());
        assertEquals(35, persons.get(1).getAge());
    }

    @Test
    void movesCsvFileToArchiveAfterProcessing() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        var csv = dataDir.resolve("test.csv");
        Files.writeString(csv, "Name,Age\nAlice,28\n");

        var watcher = new PersonFileWatcher(dataDir.toString(), archiveDir.toString());
        watcher.processAll();

        assertTrue(Files.notExists(csv));
        assertEquals(1, Files.list(archiveDir).count());
        assertTrue(Files.list(archiveDir).anyMatch(p -> p.getFileName().toString().endsWith(".csv")));
    }

    @Test
    void returnsEmptyListWhenNoCsvFiles() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));

        var watcher = new PersonFileWatcher(dataDir.toString(), archiveDir.toString());
        assertTrue(watcher.processAll().isEmpty());
    }

    @Test
    void skipsNonCsvFiles() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        Files.writeString(dataDir.resolve("notes.txt"), "not csv");

        var watcher = new PersonFileWatcher(dataDir.toString(), archiveDir.toString());
        assertTrue(watcher.processAll().isEmpty());
    }

    @Test
    void createsArchiveDirectoryIfNotExists() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = tempDir.resolve("archive"); // not yet created
        Files.writeString(dataDir.resolve("people.csv"), "Name,Age\nAlice,28\n");

        var watcher = new PersonFileWatcher(dataDir.toString(), archiveDir.toString());
        watcher.processAll();

        assertTrue(Files.isDirectory(archiveDir));
        assertEquals(1, Files.list(archiveDir).count());
    }
}
