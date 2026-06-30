package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void writesProfilesToTimestampedFileInDirectory() throws IOException {
        var exporter = new ProfileExporter(tempDir.toString());

        var profiles = List.of(
            createProfile("Alice", 28, "Toronto", "Engineer"),
            createProfile("Bob", 35, "New York", "Manager"));

        exporter.onProfilesRebuilt(new ProfilesRebuiltEvent(this, profiles));

        var files = Files.list(tempDir)
            .filter(f -> f.getFileName().toString().startsWith("profiles-"))
            .toList();
        assertEquals(1, files.size());

        var output = files.get(0);
        assertTrue(output.getFileName().toString().endsWith(".csv"));

        var lines = Files.readAllLines(output);
        assertEquals(3, lines.size());
        assertEquals("Name,Age,City,Occupation", lines.get(0));
        assertEquals("Alice,28,Toronto,Engineer", lines.get(1));
        assertEquals("Bob,35,New York,Manager", lines.get(2));
    }

    @Test
    void createsNewFileOnEachEvent() throws IOException {
        var exporter = new ProfileExporter(tempDir.toString());

        exporter.onProfilesRebuilt(new ProfilesRebuiltEvent(this, List.of()));
        exporter.onProfilesRebuilt(new ProfilesRebuiltEvent(this, List.of()));

        var files = Files.list(tempDir)
            .filter(f -> f.getFileName().toString().startsWith("profiles-"))
            .toList();
        assertEquals(2, files.size());
    }

    private Profile createProfile(String name, int age, String city, String occupation) {
        var p = new Profile();
        p.setName(name);
        p.setAge(age);
        p.setCity(city);
        p.setOccupation(occupation);
        return p;
    }
}
