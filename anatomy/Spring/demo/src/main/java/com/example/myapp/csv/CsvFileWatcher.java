package com.example.myapp.csv;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public abstract class CsvFileWatcher<T> {

    private final Path dataDir;
    private final Path archiveDir;

    protected CsvFileWatcher(String dataDir, String archiveDir) {
        this.dataDir = Path.of(dataDir);
        this.archiveDir = Path.of(archiveDir);
    }

    protected abstract Class<T> getType();

    public List<T> processAll() {
        ensureArchiveDir();
        ensureDataDir();
        var all = new ArrayList<T>();

        try (var files = listCsvFiles()) {
            for (var csv : (Iterable<Path>) files::iterator) {
                all.addAll(loadFrom(csv));
                archive(csv);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to process CSV files", e);
        }

        return all;
    }

    private void ensureArchiveDir() {
        try {
            Files.createDirectories(archiveDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create archive directory", e);
        }
    }

    private void ensureDataDir() {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create data directory " + dataDir, e);
        }
    }

    private Stream<Path> listCsvFiles() throws IOException {
        if (!Files.isDirectory(dataDir)) {
            return Stream.of();
        }
        return Files.list(dataDir)
            .filter(p -> p.getFileName().toString().endsWith(".csv"))
            .sorted(Comparator.comparing(p -> p.getFileName().toString()));
    }

    private List<T> loadFrom(Path csv) {
        var lines = readLines(csv);
        return CsvLoader.load(getType(), lines);
    }

    private List<String> readLines(Path csv) {
        try {
            return Files.readAllLines(csv);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read " + csv, e);
        }
    }

    private void archive(Path csv) {
        try {
            var target = archiveDir.resolve(csv.getFileName());
            Files.move(csv, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to archive " + csv, e);
        }
    }
}
