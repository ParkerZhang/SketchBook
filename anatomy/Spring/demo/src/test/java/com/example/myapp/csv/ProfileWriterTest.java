package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileWriterTest {

    @TempDir
    Path tempDir;

    @Test
    void writesHeaderAndDataRows() throws IOException {
        var profiles = List.of(
            createProfile("Alice", 28, "Toronto", "Engineer"),
            createProfile("Bob", 35, "New York", "Manager"));

        var output = tempDir.resolve("profiles.csv");
        ProfileWriter.write(profiles, output);

        var lines = Files.readAllLines(output);
        assertEquals(3, lines.size());
        assertEquals("Name,Age,City,Occupation", lines.get(0));
        assertEquals("Alice,28,Toronto,Engineer", lines.get(1));
        assertEquals("Bob,35,New York,Manager", lines.get(2));
    }

    @Test
    void handlesNullCityAndOccupation() throws IOException {
        var profiles = List.of(createProfile("Eve", 29, null, null));

        var output = tempDir.resolve("profiles.csv");
        ProfileWriter.write(profiles, output);

        var lines = Files.readAllLines(output);
        assertEquals(2, lines.size());
        assertEquals("Eve,29,,", lines.get(1));
    }

    @Test
    void writesEmptyListAsHeaderOnly() throws IOException {
        var output = tempDir.resolve("empty.csv");
        ProfileWriter.write(List.of(), output);

        var lines = Files.readAllLines(output);
        assertEquals(1, lines.size());
        assertEquals("Name,Age,City,Occupation", lines.get(0));
    }

    @Test
    void returnsContentAsString() {
        var profiles = List.of(
            createProfile("Alice", 28, "Toronto", "Engineer"),
            createProfile("Bob", 35, null, null));

        var csv = ProfileWriter.writeToString(profiles);

        assertEquals("Name,Age,City,Occupation\nAlice,28,Toronto,Engineer\nBob,35,,", csv);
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
