package com.example.myapp.csv;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Service
@ConditionalOnProperty(name = "app.csv.tester.enabled", havingValue = "true")
public class CsvTesterService {

    private static final Logger log = LoggerFactory.getLogger(CsvTesterService.class);

    private static final String[] NAMES = {
        "Alice", "Bob", "Charlie", "Diana", "Eve", "Frank",
        "Grace", "Hank", "Ivy", "Jack", "Kate", "Liam"
    };

    private static final String[] CITIES = {
        "New York", "Toronto", "London", "Tokyo", "Paris",
        "Berlin", "Sydney", "Mumbai", "Chicago", "Seattle"
    };

    private static final String[] OCCUPATIONS = {
        "Engineer", "Manager", "Designer", "Analyst",
        "Developer", "Architect", "Consultant", "Scientist",
        "Writer", "Nurse"
    };

    private final Path peopleDataDir;
    private final Path employeeDataDir;
    private final PersonStore personStore;
    private final Random random = new Random();
    private final AtomicLong counter = new AtomicLong();

    private ScheduledExecutorService executor;
    private volatile boolean stopped;

    public CsvTesterService(
            @Value("${app.csv.data-folder}") String peopleDataDir,
            @Value("${app.csv.employee.data-folder}") String employeeDataDir,
            PersonStore personStore) {
        this.peopleDataDir = Path.of(peopleDataDir);
        this.employeeDataDir = Path.of(employeeDataDir);
        this.personStore = personStore;
    }

    @PostConstruct
    void start() {
        try {
            Files.createDirectories(peopleDataDir);
            Files.createDirectories(employeeDataDir);
            log.info("CSV tester data dirs ready: {} and {}", peopleDataDir.toAbsolutePath(),
                employeeDataDir.toAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to create tester data directories", e);
            return;
        }
        executor = Executors.newScheduledThreadPool(2);
        executor.scheduleWithFixedDelay(this::burstCycle, 2, 30, TimeUnit.SECONDS);
        executor.scheduleWithFixedDelay(this::validateProfiles, 10, 15, TimeUnit.SECONDS);
        log.info("CSV tester started (burst mode: 5 files every 30s)");
    }

    void burstCycle() {
        if (stopped) return;
        log.info("Burst: generating files rapidly");
        for (int i = 0; i < 5; i++) {
            if (stopped) return;
            generatePeopleFile();
            generateEmployeeFile();
            if (i < 4) sleep(800);
        }
        log.info("Burst complete, pausing...");
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            stopped = true;
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    void stop() {
        stopped = true;
        if (executor != null) {
            executor.shutdownNow();
            try {
                executor.awaitTermination(3, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    void generatePeopleFile() {
        if (stopped) return;
        try {
            ensureDir(peopleDataDir);
            int count = 1 + random.nextInt(4);
            var chosen = pickRandom(NAMES, count);
            var lines = new ArrayList<String>();
            lines.add("Name,Age");
            for (var name : chosen) {
                lines.add(name + "," + (20 + random.nextInt(41)));
            }
            var file = writeFile(peopleDataDir, lines);
            log.debug("Wrote people CSV: {} records -> {}", count, file);
        } catch (Exception e) {
            log.warn("Failed to generate people file", e);
        }
    }

    void generateEmployeeFile() {
        if (stopped) return;
        try {
            ensureDir(employeeDataDir);
            int count = 1 + random.nextInt(3);
            var chosen = pickRandom(NAMES, count);
            var lines = new ArrayList<String>();
            lines.add("Name,Age,City,Occupation,Salary");
            for (var name : chosen) {
                lines.add(name + ","
                    + (20 + random.nextInt(41)) + ","
                    + CITIES[random.nextInt(CITIES.length)] + ","
                    + OCCUPATIONS[random.nextInt(OCCUPATIONS.length)] + ","
                    + (50000 + random.nextInt(100000)));
            }
            var file = writeFile(employeeDataDir, lines);
            log.debug("Wrote employee CSV: {} records -> {}", count, file);
        } catch (Exception e) {
            log.warn("Failed to generate employee file", e);
        }
    }

    Path writeFile(Path dir, List<String> lines) throws IOException {
        var filename = "tester-"
            + timestamp() + "-"
            + counter.incrementAndGet() + ".csv";
        var file = dir.resolve(filename);
        Files.write(file, lines);
        return file;
    }

    private static void ensureDir(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            Files.createDirectories(dir);
        }
    }

    private static String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
    }

    private void validateProfiles() {
        if (stopped) return;
        try {
            var profiles = personStore.buildProfiles();
            for (var p : profiles) {
                if (p.getName() == null || p.getAge() <= 0) {
                    log.warn("Invalid profile detected: {}", p);
                }
            }
            log.info("Validation OK — {} profiles", profiles.size());
        } catch (Exception e) {
            log.error("Profile validation failed", e);
        }
    }

    private String[] pickRandom(String[] pool, int count) {
        var copy = pool.clone();
        for (int i = 0; i < count; i++) {
            int j = i + random.nextInt(pool.length - i);
            var tmp = copy[i];
            copy[i] = copy[j];
            copy[j] = tmp;
        }
        return Arrays.copyOf(copy, count);
    }
}
