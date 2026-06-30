package com.example.myapp.csv;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
@ConditionalOnProperty(name = "app.csv.tester.enabled", havingValue = "true")
public class CsvReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(CsvReconciliationService.class);

    private final Path peopleArchiveDir;
    private final Path employeeArchiveDir;
    private final PersonStore personStore;
    private final EmployeeStore employeeStore;

    private String lastReconciledFile = "";

    @PostConstruct
    void init() {
        try {
            lastReconciledFile = initWatermark(peopleArchiveDir);
            var empLatest = initWatermark(employeeArchiveDir);
            if (empLatest.compareTo(lastReconciledFile) > 0) {
                lastReconciledFile = empLatest;
            }
            if (!lastReconciledFile.isEmpty()) {
                log.info("Reconciliation watermark initialized to '{}' — files before this are skipped", lastReconciledFile);
            }
        } catch (IOException e) {
            log.warn("Failed to initialize reconciliation watermark, will reconcile from start", e);
        }
    }

    private static String initWatermark(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return "";
        try (var files = Files.list(dir)) {
            return files
                .filter(p -> p.getFileName().toString().endsWith(".csv"))
                .map(p -> p.getFileName().toString())
                .max(Comparator.naturalOrder())
                .orElse("");
        }
    }

    public CsvReconciliationService(
            @Value("${app.csv.archive-folder}") String peopleArchiveDir,
            @Value("${app.csv.employee.archive-folder}") String employeeArchiveDir,
            PersonStore personStore,
            EmployeeStore employeeStore) {
        this.peopleArchiveDir = Path.of(peopleArchiveDir);
        this.employeeArchiveDir = Path.of(employeeArchiveDir);
        this.personStore = personStore;
        this.employeeStore = employeeStore;
    }

    @Scheduled(fixedDelay = 60000)
    public void reconcile() {
        if (!Files.isDirectory(peopleArchiveDir) && !Files.isDirectory(employeeArchiveDir)) {
            return;
        }

        var expectedPeople = new ArrayList<Person>();
        var expectedEmployees = new ArrayList<Employee>();

        try {
            expectedPeople.addAll(parseNewArchivedFiles(peopleArchiveDir, Person.class));
            expectedEmployees.addAll(parseNewArchivedFiles(employeeArchiveDir, Employee.class));
        } catch (Exception e) {
            log.error("Reconciliation: failed to parse archived files", e);
            return;
        }

        if (expectedPeople.isEmpty() && expectedEmployees.isEmpty()) {
            return;
        }

        var profiles = personStore.buildProfiles();
        var profileNames = profiles.stream()
            .map(Profile::getName)
            .collect(Collectors.toSet());

        var missingPeople = new ArrayList<String>();
        for (var p : expectedPeople) {
            if (!profileNames.contains(p.getName())) {
                missingPeople.add(p.getName() + " (age " + p.getAge() + ")");
            }
        }

        var personNamesInProfile = new HashSet<String>();
        for (var p : profiles) {
            personNamesInProfile.add(p.getName());
        }

        var missingEmployees = new ArrayList<String>();
        for (var e : expectedEmployees) {
            var match = profiles.stream()
                .filter(p -> p.getName().equals(e.getName()))
                .findFirst();
            if (match.isEmpty()) {
                missingEmployees.add(e.getName() + " (age " + e.getAge() + ")");
            } else {
                var p = match.get();
                if (!equalsNullable(p.getCity(), e.getCity())) {
                    log.warn("Reconciliation: city mismatch for {}: profile='{}', expected='{}'",
                        e.getName(), p.getCity(), e.getCity());
                }
                if (!equalsNullable(p.getOccupation(), e.getOccupation())) {
                    log.warn("Reconciliation: occupation mismatch for {}: profile='{}', expected='{}'",
                        e.getName(), p.getOccupation(), e.getOccupation());
                }
            }
        }

        if (!missingPeople.isEmpty()) {
            log.warn("Reconciliation: {} people missing from profiles: {}", missingPeople.size(), missingPeople);
        }
        if (!missingEmployees.isEmpty()) {
            log.warn("Reconciliation: {} employees missing from profiles: {}", missingEmployees.size(), missingEmployees);
        }

        log.info("Reconciliation: {} archived files checked, {} people, {} employees, {} profiles — {} missing, {} mismatches",
            expectedPeople.size() + expectedEmployees.size(),
            expectedPeople.size(), expectedEmployees.size(), profiles.size(),
            missingPeople.size() + missingEmployees.size(), 0);
    }

    private <T> List<T> parseNewArchivedFiles(Path archiveDir, Class<T> type) throws IOException {
        if (!Files.isDirectory(archiveDir)) {
            return List.of();
        }

        var result = new ArrayList<T>();

        try (var files = Files.list(archiveDir)) {
            var newFiles = files
                .filter(p -> p.getFileName().toString().endsWith(".csv"))
                .filter(p -> p.getFileName().toString().compareTo(lastReconciledFile) > 0)
                .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                .toList();

            for (var f : newFiles) {
                try {
                    var lines = Files.readAllLines(f);
                    result.addAll(CsvLoader.load(type, lines));
                    lastReconciledFile = f.getFileName().toString();
                } catch (Exception e) {
                    log.warn("Reconciliation: failed to parse {}", f, e);
                }
            }
        }

        return result;
    }

    private static boolean equalsNullable(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }
}
