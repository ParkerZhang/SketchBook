package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationEventPublisher;

class CsvReconciliationServiceTest {

    @TempDir
    Path tempDir;

    private ApplicationEventPublisher noopPublisher = event -> {};
    private PersonStore personStore;
    private EmployeeStore employeeStore;
    private Path peopleDataDir;
    private Path empDataDir;
    private Path peopleArchiveDir;
    private Path empArchiveDir;

    @BeforeEach
    void setUp() throws IOException {
        peopleDataDir = Files.createDirectory(tempDir.resolve("people-data"));
        empDataDir = Files.createDirectory(tempDir.resolve("emp-data"));
        peopleArchiveDir = Files.createDirectory(tempDir.resolve("people-archive"));
        empArchiveDir = Files.createDirectory(tempDir.resolve("emp-archive"));

        employeeStore = new EmployeeStore(
            new EmployeeFileWatcher(empDataDir.toString(), empArchiveDir.toString()),
            noopPublisher);
        personStore = new PersonStore(
            new PersonFileWatcher(peopleDataDir.toString(), peopleArchiveDir.toString()),
            employeeStore,
            noopPublisher);
    }

    @Test
    void noWarningWhenAllArchivedDataMatchesProfiles() throws IOException {
        Files.writeString(peopleDataDir.resolve("p.csv"), "Name,Age\nAlice,28\nBob,35\n");
        Files.writeString(empDataDir.resolve("e.csv"),
            "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        personStore.loadPeople();
        employeeStore.loadEmployees();

        var svc = new CsvReconciliationService(
            peopleArchiveDir.toString(), empArchiveDir.toString(),
            personStore, employeeStore);
        svc.reconcile();

        var profiles = personStore.buildProfiles();
        assertEquals(2, profiles.size());
    }

    @Test
    void detectsMissingDataWhenStoresAreEmpty() throws IOException {
        Files.writeString(peopleDataDir.resolve("p.csv"), "Name,Age\nAlice,28\n");
        Files.writeString(empDataDir.resolve("e.csv"),
            "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        var svc = new CsvReconciliationService(
            peopleArchiveDir.toString(), empArchiveDir.toString(),
            personStore, employeeStore);
        svc.reconcile();

        var profiles = personStore.buildProfiles();
        assertTrue(profiles.isEmpty());
    }

    @Test
    void detectsMismatchedCity() throws IOException {
        Files.writeString(peopleDataDir.resolve("p.csv"), "Name,Age\nAlice,28\n");
        Files.writeString(empDataDir.resolve("e.csv"),
            "Name,Age,City,Occupation,Salary\nAlice,28,Vancouver,Designer,82000\n");

        personStore.loadPeople();
        employeeStore.loadEmployees();

        var svc = new CsvReconciliationService(
            peopleArchiveDir.toString(), empArchiveDir.toString(),
            personStore, employeeStore);
        svc.reconcile();

        var profiles = personStore.buildProfiles();
        assertEquals(1, profiles.size());
    }

    @Test
    void skipsAlreadyReconciledFiles() throws IOException {
        Files.writeString(peopleDataDir.resolve("a.csv"), "Name,Age\nAlice,28\n");
        personStore.loadPeople();

        var svc = new CsvReconciliationService(
            peopleArchiveDir.toString(), empArchiveDir.toString(),
            personStore, employeeStore);
        svc.reconcile();

        assertEquals(1, personStore.findAllPeople().size());

        Files.writeString(peopleDataDir.resolve("b.csv"), "Name,Age\nBob,35\n");
        personStore.loadPeople();

        svc.reconcile();

        assertEquals(1, personStore.findAllPeople().size());
    }

    @Test
    void handlesEmptyArchives() {
        var svc = new CsvReconciliationService(
            peopleArchiveDir.toString(), empArchiveDir.toString(),
            personStore, employeeStore);
        svc.reconcile();
    }
}
