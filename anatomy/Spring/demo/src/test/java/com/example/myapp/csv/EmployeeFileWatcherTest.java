package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EmployeeFileWatcherTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsEmployeeFromCsvFile() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        Files.writeString(dataDir.resolve("employees.csv"),
            "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\nBob,35,New York,Manager,110000\n");

        var watcher = new EmployeeFileWatcher(dataDir.toString(), archiveDir.toString());
        var employees = watcher.processAll();

        assertEquals(2, employees.size());
        assertEquals("Alice", employees.get(0).getName());
        assertEquals(28, employees.get(0).getAge());
        assertEquals("Toronto", employees.get(0).getCity());
        assertEquals("Engineer", employees.get(0).getOccupation());
        assertEquals(95000.0, employees.get(0).getSalary(), 0.001);
        assertEquals("Bob", employees.get(1).getName());
        assertEquals(35, employees.get(1).getAge());
        assertEquals("New York", employees.get(1).getCity());
        assertEquals("Manager", employees.get(1).getOccupation());
        assertEquals(110000.0, employees.get(1).getSalary(), 0.001);
    }

    @Test
    void movesCsvFileToArchive() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        var csv = dataDir.resolve("emps.csv");
        Files.writeString(csv, "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        new EmployeeFileWatcher(dataDir.toString(), archiveDir.toString()).processAll();

        assertTrue(Files.notExists(csv));
        assertEquals(1, Files.list(archiveDir).count());
    }

    @Test
    void returnsEmptyListWhenNoCsvFiles() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));

        assertTrue(new EmployeeFileWatcher(dataDir.toString(), archiveDir.toString())
            .processAll().isEmpty());
    }

    @Test
    void createsArchiveDirectoryIfNotExists() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = tempDir.resolve("archive");
        Files.writeString(dataDir.resolve("data.csv"), "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        new EmployeeFileWatcher(dataDir.toString(), archiveDir.toString()).processAll();

        assertTrue(Files.isDirectory(archiveDir));
        assertEquals(1, Files.list(archiveDir).count());
    }

    @Test
    void processesAllCsvFilesInOrder() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("data"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        Files.writeString(dataDir.resolve("b.csv"), "Name,Age,City,Occupation,Salary\nBob,35,New York,Manager,110000\n");
        Files.writeString(dataDir.resolve("a.csv"), "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        var employees = new EmployeeFileWatcher(dataDir.toString(), archiveDir.toString()).processAll();

        assertEquals(2, employees.size());
        assertEquals("Alice", employees.get(0).getName());
        assertEquals("Bob", employees.get(1).getName());
    }
}
