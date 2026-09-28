package local.example.pipeline;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class DailyRolloverSimulatorJob {
    private static final Pattern ARCHIVE_PATTERN = Pattern.compile("data-(\\d{8})\\.zip");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String NON_INTERACTIVE = "--non-interactive";

    private DailyRolloverSimulatorJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 2 || args.length > 4) {
            throw new IllegalArgumentException(
                "Usage: DailyRolloverSimulatorJob <archive-directory> <new-run-root> "
                    + "[dataset-config.properties] [--non-interactive]");
        }

        Path archiveRoot = Path.of(args[0]).toAbsolutePath().normalize();
        Path runRoot = Path.of(args[1]).toAbsolutePath().normalize();
        Path config = Path.of("data/pipeline.properties").toAbsolutePath().normalize();
        boolean configProvided = false;
        boolean interactive = true;
        for (int i = 2; i < args.length; i++) {
            if (args[i].equals(NON_INTERACTIVE)) {
                interactive = false;
            } else if (!configProvided) {
                config = Path.of(args[i]).toAbsolutePath().normalize();
                configProvided = true;
            } else {
                throw new IllegalArgumentException("Unexpected argument: " + args[i]);
            }
        }
        if (!Files.isDirectory(archiveRoot)) {
            throw new IllegalArgumentException("Archive directory does not exist: " + archiveRoot);
        }
        if (!Files.isRegularFile(config)) {
            throw new IllegalArgumentException("Dataset config does not exist: " + config);
        }

        List<Archive> archives = findArchives(archiveRoot);
        validateDailySequence(archives);

        Files.createDirectories(runRoot);
        Path incomingRoot = runRoot.resolve("incoming");
        Path servingRoot = runRoot.resolve("serving");
        Path outgoingRoot = runRoot.resolve("outgoing");
        for (Path managedRoot : List.of(incomingRoot, servingRoot, outgoingRoot)) {
            if (Files.exists(managedRoot)) {
                throw new IllegalArgumentException(
                    "Run output already exists; choose a fresh run root: " + managedRoot);
            }
        }

        BufferedReader console = new BufferedReader(
            new InputStreamReader(System.in, StandardCharsets.UTF_8));
        int completed = 0;
        boolean stoppedEarly = false;
        for (int i = 0; i < archives.size(); i++) {
            Archive archive = archives.get(i);
            System.out.println();
            System.out.println(
                "=== Day " + (i + 1) + "/" + archives.size() + ": " + archive.date() + " ===");
            ZipIncomingJob.main(new String[] {
                archive.path().toString(),
                incomingRoot.toString()
            });
            IncomingPipelineJob.main(new String[] {
                archive.date().format(DATE_FORMAT),
                incomingRoot.toString(),
                servingRoot.toString(),
                outgoingRoot.toString(),
                config.toString()
            });
            completed++;
            System.out.println("=== Results for " + archive.date() + " are shown above ===");

            if (interactive && i + 1 < archives.size()
                && !confirmNextDay(console, archive.date())) {
                stoppedEarly = true;
                break;
            }
        }
        if (stoppedEarly) {
            System.out.println(
                "Simulation stopped after " + completed + "/" + archives.size()
                    + " archive(s); results remain in " + runRoot);
        } else {
            System.out.println(
                "Simulated " + completed + " daily archive(s) into " + runRoot);
        }
    }

    private static boolean confirmNextDay(BufferedReader console, LocalDate currentDate)
        throws IOException {
        while (true) {
            System.out.print("Roll to the next day after " + currentDate + "? [Y/n] ");
            System.out.flush();
            String answer = console.readLine();
            if (answer == null) {
                throw new IllegalStateException(
                    "Interactive input ended; rerun with " + NON_INTERACTIVE
                        + " for unattended simulations.");
            }
            String normalized = answer.trim().toLowerCase(Locale.ROOT);
            if (normalized.isEmpty() || normalized.equals("y") || normalized.equals("yes")) {
                return true;
            }
            if (normalized.equals("n") || normalized.equals("no")) {
                return false;
            }
            System.out.println("Enter y to continue or n to stop.");
        }
    }

    private static List<Archive> findArchives(Path archiveRoot) throws IOException {
        List<Archive> archives = new ArrayList<>();
        try (Stream<Path> paths = Files.list(archiveRoot)) {
            for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
                String name = path.getFileName().toString();
                if (!name.endsWith(".zip")) {
                    continue;
                }
                Matcher matcher = ARCHIVE_PATTERN.matcher(name);
                if (!matcher.matches()) {
                    throw new IllegalArgumentException(
                        "Archive name must match data-yyyyMMdd.zip: " + name);
                }
                archives.add(new Archive(
                    path,
                    LocalDate.parse(matcher.group(1), DATE_FORMAT)));
            }
        }
        if (archives.isEmpty()) {
            throw new IllegalArgumentException(
                "No data-yyyyMMdd.zip archives found in " + archiveRoot);
        }
        archives.sort(Comparator.comparing(Archive::date));
        return archives;
    }

    private static void validateDailySequence(List<Archive> archives) {
        for (int i = 1; i < archives.size(); i++) {
            LocalDate expected = archives.get(i - 1).date().plusDays(1);
            LocalDate actual = archives.get(i).date();
            if (!actual.equals(expected)) {
                throw new IllegalArgumentException(
                    "Archives must be consecutive daily dates; expected " + expected
                        + " but found " + actual);
            }
        }
    }

    private record Archive(Path path, LocalDate date) {}
}
