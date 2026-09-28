package local.example.pipeline;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ZipIncomingJob {
    private static final Pattern ARCHIVE_PATTERN = Pattern.compile("data-(\\d{8})\\.zip");
    private static final Pattern CSV_PATTERN = Pattern.compile("([A-Za-z0-9_-]+)-(\\d{8})\\.csv");

    private ZipIncomingJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 2) {
            throw new IllegalArgumentException(
                "Usage: ZipIncomingJob <data-yyyyMMdd.zip> [incoming-root]");
        }

        Path archive = Path.of(args[0]).toAbsolutePath().normalize();
        Path incomingRoot = Path.of(args.length == 2 ? args[1] : "data/incoming")
            .toAbsolutePath()
            .normalize();
        if (!Files.isRegularFile(archive)) {
            throw new IllegalArgumentException("ZIP archive does not exist: " + archive);
        }

        Matcher archiveName = ARCHIVE_PATTERN.matcher(archive.getFileName().toString());
        if (!archiveName.matches()) {
            throw new IllegalArgumentException(
                "Archive name must match data-yyyyMMdd.zip: " + archive.getFileName());
        }
        LocalDate archiveDate = LocalDate.parse(
            archiveName.group(1), DateTimeFormatter.BASIC_ISO_DATE);

        Files.createDirectories(incomingRoot);
        Path stagingRoot = incomingRoot.resolve(".zip-stage-" + UUID.randomUUID());
        Files.createDirectory(stagingRoot);
        try {
            List<StagedFile> files = extractAndValidate(archive, archiveDate, stagingRoot);
            publishFiles(files, stagingRoot, incomingRoot);
            System.out.println(
                "Normalized " + files.size() + " CSV file(s) from " + archive
                    + " into " + incomingRoot);
        } finally {
            deleteRecursively(stagingRoot);
        }
    }

    private static List<StagedFile> extractAndValidate(
        Path archive,
        LocalDate archiveDate,
        Path stagingRoot
    ) throws IOException {
        List<StagedFile> files = new ArrayList<>();
        try (InputStream input = Files.newInputStream(archive);
             ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zip.closeEntry();
                    continue;
                }

                Path entryPath = Path.of(entry.getName());
                Path entryName = entryPath.getFileName();
                if (entryName == null) {
                    throw new IOException("Invalid ZIP entry path: " + entry.getName());
                }
                Matcher csvName = CSV_PATTERN.matcher(entryName.toString());
                if (!csvName.matches()) {
                    throw new IOException(
                        "ZIP entries must be named datatype-yyyyMMdd.csv: " + entry.getName());
                }

                LocalDate fileDate = LocalDate.parse(
                    csvName.group(2), DateTimeFormatter.BASIC_ISO_DATE);
                if (!fileDate.equals(archiveDate)) {
                    throw new IOException(
                        "CSV date " + fileDate + " does not match archive date " + archiveDate
                            + ": " + entry.getName());
                }

                String dataType = csvName.group(1).toLowerCase(Locale.ROOT);
                String fileName = dataType + "-" + csvName.group(2) + ".csv";
                Path relativePath = Path.of(dataType, fileName);
                Path stagedFile = stagingRoot.resolve(relativePath).normalize();
                if (!stagedFile.startsWith(stagingRoot) || Files.exists(stagedFile)) {
                    throw new IOException("Duplicate or invalid CSV entry: " + entry.getName());
                }
                Files.createDirectories(stagedFile.getParent());
                Files.copy(zip, stagedFile);
                zip.closeEntry();
                files.add(new StagedFile(stagedFile, relativePath));
            }
        }

        if (files.isEmpty()) {
            throw new IOException("ZIP archive contains no datatype-yyyyMMdd.csv files.");
        }
        return files;
    }

    private static void publishFiles(
        List<StagedFile> files,
        Path stagingRoot,
        Path incomingRoot
    ) throws IOException {
        Map<Path, Path> backups = new LinkedHashMap<>();
        List<Path> installed = new ArrayList<>();
        Path backupRoot = stagingRoot.resolve(".backups");
        try {
            for (StagedFile file : files) {
                Path target = incomingRoot.resolve(file.relativePath()).normalize();
                if (!target.startsWith(incomingRoot)) {
                    throw new IOException("Invalid normalized destination: " + target);
                }
                Files.createDirectories(target.getParent());
                if (Files.exists(target)) {
                    if (!Files.isRegularFile(target)) {
                        throw new IOException(
                            "Destination exists but is not a regular file: " + target);
                    }
                    Path backup = backupRoot.resolve(file.relativePath());
                    Files.createDirectories(backup.getParent());
                    move(target, backup);
                    backups.put(target, backup);
                }
                move(file.stagedPath(), target);
                installed.add(target);
            }
        } catch (IOException | RuntimeException failure) {
            for (int i = installed.size() - 1; i >= 0; i--) {
                try {
                    Files.deleteIfExists(installed.get(i));
                } catch (IOException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            List<Map.Entry<Path, Path>> previousFiles = new ArrayList<>(backups.entrySet());
            for (int i = previousFiles.size() - 1; i >= 0; i--) {
                Map.Entry<Path, Path> previous = previousFiles.get(i);
                try {
                    if (Files.exists(previous.getValue())) {
                        move(previous.getValue(), previous.getKey());
                    }
                } catch (IOException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            throw failure;
        }
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(source, target);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(path)) {
            for (Path item : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(item);
            }
        }
    }

    private record StagedFile(Path stagedPath, Path relativePath) {}
}
