package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationEventPublisher;

class ProfileServiceTest {

    @TempDir
    Path tempDir;

    private PersonStore personStore;
    private EmployeeStore employeeStore;
    private ProfileService profileService;

    @BeforeEach
    void setUp() throws IOException {
        var peopleDir = Files.createDirectory(tempDir.resolve("people"));
        var empDir = Files.createDirectory(tempDir.resolve("emps"));
        var archiveDir = Files.createDirectory(tempDir.resolve("archive"));

        Files.writeString(peopleDir.resolve("p.csv"), "Name,Age\nAlice,28\nBob,35\nEve,29\n");
        Files.writeString(empDir.resolve("e.csv"),
            "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\nBob,35,New York,Manager,110000\n");

        ApplicationEventPublisher publisher = event -> {};
        employeeStore = new EmployeeStore(
            new EmployeeFileWatcher(empDir.toString(), archiveDir.toString()),
            publisher);
        personStore = new PersonStore(
            new PersonFileWatcher(peopleDir.toString(), archiveDir.toString()),
            employeeStore,
            publisher);
        profileService = new ProfileService(personStore, publisher, Duration.ZERO);
    }

    @Test
    void findAllReturnsEmptyBeforeFirstLoad() {
        assertTrue(profileService.findAll().isEmpty());
    }

    @Test
    void rebuildCreatesProfilesFromLoadedData() {
        employeeStore.loadEmployees();
        personStore.loadPeople();
        profileService.rebuild();

        var profiles = profileService.findAll();
        assertEquals(3, profiles.size());

        var alice = profiles.get(0);
        assertEquals("Alice", alice.getName());
        assertEquals(28, alice.getAge());
        assertEquals("Toronto", alice.getCity());
        assertEquals("Engineer", alice.getOccupation());

        var eve = profiles.get(2);
        assertEquals("Eve", eve.getName());
        assertEquals(29, eve.getAge());
        assertNull(eve.getCity());
        assertNull(eve.getOccupation());
    }

    @Test
    void eventListenerBuildsProfilesAutomatically() {
        profileService.onDataLoaded(new DataLoadedEvent(this));

        var profiles = profileService.findAll();
        assertTrue(profiles.isEmpty());

        employeeStore.loadEmployees();
        personStore.loadPeople();

        profileService.onDataLoaded(new DataLoadedEvent(this));
        assertEquals(3, profileService.findAll().size());
    }
}
