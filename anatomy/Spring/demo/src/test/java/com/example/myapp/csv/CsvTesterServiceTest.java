package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationEventPublisher;

class CsvTesterServiceTest {

    @TempDir
    Path tempDir;

    private final ApplicationEventPublisher noopPublisher = event -> {};

    @Test
    void generatesValidPeopleCsv() throws IOException {
        var peopleDir = Files.createDirectory(tempDir.resolve("people"));
        var empDir = Files.createDirectory(tempDir.resolve("emps"));
        var store = new PersonStore(
            new PersonFileWatcher(peopleDir.toString(), tempDir.resolve("par").toString()),
            new EmployeeStore(
                new EmployeeFileWatcher(empDir.toString(), tempDir.resolve("ear").toString()),
                noopPublisher),
            noopPublisher);

        var tester = new CsvTesterService(peopleDir.toString(), empDir.toString(), store);
        tester.generatePeopleFile();

        var files = Files.list(peopleDir).toList();
        assertFalse(files.isEmpty());

        for (var f : files) {
            var lines = Files.readAllLines(f);
            assertTrue(lines.size() >= 2);
            assertEquals("Name,Age", lines.get(0));
            for (int i = 1; i < lines.size(); i++) {
                var parts = lines.get(i).split(",");
                assertEquals(2, parts.length);
                assertFalse(parts[0].isBlank());
                assertDoesNotThrow(() -> Integer.parseInt(parts[1].trim()));
            }
        }
    }

    @Test
    void generatesValidEmployeeCsv() throws IOException {
        var peopleDir = Files.createDirectory(tempDir.resolve("people"));
        var empDir = Files.createDirectory(tempDir.resolve("emps"));
        var store = new PersonStore(
            new PersonFileWatcher(peopleDir.toString(), tempDir.resolve("par").toString()),
            new EmployeeStore(
                new EmployeeFileWatcher(empDir.toString(), tempDir.resolve("ear").toString()),
                noopPublisher),
            noopPublisher);

        var tester = new CsvTesterService(peopleDir.toString(), empDir.toString(), store);
        tester.generateEmployeeFile();

        var files = Files.list(empDir).toList();
        assertFalse(files.isEmpty());

        for (var f : files) {
            var lines = Files.readAllLines(f);
            assertTrue(lines.size() >= 2);
            assertEquals("Name,Age,City,Occupation,Salary", lines.get(0));
            for (int i = 1; i < lines.size(); i++) {
                var parts = lines.get(i).split(",");
                assertEquals(5, parts.length);
                assertFalse(parts[0].isBlank());
                assertDoesNotThrow(() -> Integer.parseInt(parts[1].trim()));
                assertFalse(parts[2].isBlank());
                assertFalse(parts[3].isBlank());
                assertDoesNotThrow(() -> Double.parseDouble(parts[4].trim()));
            }
        }
    }

    @Test
    void generatedCsvIsLoadableByCsvLoader() throws IOException {
        var peopleDir = Files.createDirectory(tempDir.resolve("people"));
        var empDir = Files.createDirectory(tempDir.resolve("emps"));
        var store = new PersonStore(
            new PersonFileWatcher(peopleDir.toString(), tempDir.resolve("par").toString()),
            new EmployeeStore(
                new EmployeeFileWatcher(empDir.toString(), tempDir.resolve("ear").toString()),
                noopPublisher),
            noopPublisher);

        var tester = new CsvTesterService(peopleDir.toString(), empDir.toString(), store);
        tester.generatePeopleFile();

        var files = Files.list(peopleDir).toList();
        for (var f : files) {
            var lines = Files.readAllLines(f);
            var people = CsvLoader.load(Person.class, lines);
            assertFalse(people.isEmpty());
            for (var p : people) {
                assertNotNull(p.getName());
                assertTrue(p.getAge() > 0);
            }
        }

        tester.generateEmployeeFile();
        var empFiles = Files.list(empDir).toList();
        for (var f : empFiles) {
            var lines = Files.readAllLines(f);
            var employees = CsvLoader.load(Employee.class, lines);
            assertFalse(employees.isEmpty());
            for (var e : employees) {
                assertNotNull(e.getName());
                assertTrue(e.getAge() > 0);
                assertNotNull(e.getCity());
                assertNotNull(e.getOccupation());
                assertTrue(e.getSalary() > 0);
            }
        }
    }

    @Test
    void fileNamesContainTesterPrefix() throws IOException {
        var peopleDir = Files.createDirectory(tempDir.resolve("people"));
        var empDir = Files.createDirectory(tempDir.resolve("emps"));
        var store = new PersonStore(
            new PersonFileWatcher(peopleDir.toString(), tempDir.resolve("par").toString()),
            new EmployeeStore(
                new EmployeeFileWatcher(empDir.toString(), tempDir.resolve("ear").toString()),
                noopPublisher),
            noopPublisher);

        var tester = new CsvTesterService(peopleDir.toString(), empDir.toString(), store);
        tester.generatePeopleFile();

        var files = Files.list(peopleDir).toList();
        for (var f : files) {
            assertTrue(f.getFileName().toString().startsWith("tester-"));
            assertTrue(f.getFileName().toString().endsWith(".csv"));
        }
    }
}
