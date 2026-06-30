package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationEventPublisher;

class EmployeeStoreTest {

    @TempDir
    Path tempDir;

    private final ApplicationEventPublisher noopPublisher = event -> {};

    @Test
    void loadEmployeesPopulatesStore() throws IOException {
        var dataDir = Files.createDirectory(tempDir.resolve("emps"));
        var archiveDir = Files.createDirectory(tempDir.resolve("emps-archive"));
        Files.writeString(dataDir.resolve("e.csv"), "Name,Age,City,Occupation,Salary\nAlice,28,Toronto,Engineer,95000\n");

        var store = new EmployeeStore(
            new EmployeeFileWatcher(dataDir.toString(), archiveDir.toString()),
            noopPublisher);
        var loaded = store.loadEmployees();

        assertEquals(1, loaded.size());
        assertSame(loaded, store.findAllEmployees());
        assertEquals("Alice", store.findAllEmployees().get(0).getName());
    }

    @Test
    void returnsEmptyListBeforeLoading() {
        var store = new EmployeeStore(
            new EmployeeFileWatcher(Path.of("/nonexistent").toString(), Path.of("/nonexistent").toString()),
            noopPublisher);

        assertTrue(store.findAllEmployees().isEmpty());
    }
}
