package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationEventPublisher;

class PersonStoreTest {

    @TempDir
    Path tempDir;

    private final ApplicationEventPublisher noopPublisher = event -> {};

    private PersonFileWatcher personWatcher(Path dataDir, Path archiveDir) {
        return new PersonFileWatcher(dataDir.toString(), archiveDir.toString());
    }

    @Test
    void loadPeoplePopulatesStore() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("people"));
        var archiveDir = Files.createDirectory(tempDir.resolve("people-archive"));
        Files.writeString(dataDir.resolve("p.csv"), "Name,Age\nAlice,28\nBob,35\n");

        var employeeStore = new EmployeeStore(
            new EmployeeFileWatcher(Path.of("/nonexistent").toString(), Path.of("/nonexistent").toString()),
            noopPublisher);
        var store = new PersonStore(personWatcher(dataDir, archiveDir), employeeStore, noopPublisher);
        var loaded = store.loadPeople();

        assertEquals(2, loaded.size());
        assertSame(loaded, store.findAllPeople());
        assertEquals("Alice", store.findAllPeople().get(0).getName());
    }

    @Test
    void buildProfilesFromLoadedData() throws IOException {
        var peopleDir = Files.createDirectory(tempDir.resolve("people"));
        var empDir = Files.createDirectory(tempDir.resolve("emps"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));
        Files.writeString(peopleDir.resolve("p.csv"), "Name,Age\nAlice,28\nBob,35\n");
        Files.writeString(empDir.resolve("e.csv"), "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        var employeeStore = new EmployeeStore(
            new EmployeeFileWatcher(empDir.toString(), archiveDir.toString()),
            noopPublisher);
        var store = new PersonStore(
            personWatcher(peopleDir, archiveDir),
            employeeStore,
            noopPublisher);
        store.loadPeople();
        employeeStore.loadEmployees();

        var profiles = store.buildProfiles();
        assertEquals(2, profiles.size());
        assertEquals("Toronto", profiles.get(0).getCity());
        assertEquals("Engineer", profiles.get(0).getOccupation());
        assertNull(profiles.get(1).getCity());
    }

    @Test
    void returnsEmptyListBeforeLoading() {
        var employeeStore = new EmployeeStore(
            new EmployeeFileWatcher(Path.of("/nonexistent").toString(), Path.of("/nonexistent").toString()),
            noopPublisher);
        var store = new PersonStore(
            personWatcher(Path.of("/nonexistent"), Path.of("/nonexistent")),
            employeeStore,
            noopPublisher);

        assertTrue(store.findAllPeople().isEmpty());
    }
}
