package local.example.pipeline;

import static org.apache.spark.sql.functions.concat_ws;
import static org.apache.spark.sql.functions.lit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.apache.spark.sql.Column;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SaveMode;
import org.apache.spark.sql.SparkSession;

public final class ConsolidatedNetNewJob {
    private static final String HEADER = "eventtype,datatype,field,oldvalue,newvalue\n";

    private ConsolidatedNetNewJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || (args.length - 1) % 2 != 0) {
            throw new IllegalArgumentException(
                "Usage: ConsolidatedNetNewJob <output.csv> [<datatype> <net-new-parquet-dir>]...");
        }

        Path output = Path.of(args[0]).toAbsolutePath().normalize();
        if (!output.getFileName().toString().endsWith(".csv")) {
            throw new IllegalArgumentException("Consolidated output must have a .csv extension.");
        }
        Path parent = output.getParent();
        if (parent == null) {
            throw new IllegalArgumentException("Output file must have a parent directory.");
        }
        Files.createDirectories(parent);

        List<Source> sources = parseSources(args);
        Path stagedFile = parent.resolve(".net-new-stage-" + UUID.randomUUID() + ".csv");
        Path stagedDirectory = parent.resolve(".net-new-stage-" + UUID.randomUUID());
        try {
            if (sources.isEmpty()) {
                Files.writeString(stagedFile, HEADER, StandardCharsets.UTF_8);
            } else {
                writeConsolidatedCsv(sources, stagedDirectory, stagedFile);
            }
            publishFile(stagedFile, output);
            System.out.println(
                "Published consolidated net-new CSV for " + sources.size()
                    + " data type(s) to " + output);
        } finally {
            Files.deleteIfExists(stagedFile);
            deleteRecursively(stagedDirectory);
        }
    }

    private static List<Source> parseSources(String[] args) {
        List<Source> sources = new ArrayList<>();
        for (int i = 1; i < args.length; i += 2) {
            String dataType = args[i].trim();
            Path path = Path.of(args[i + 1]).toAbsolutePath().normalize();
            if (dataType.isEmpty()) {
                throw new IllegalArgumentException("Data type must not be blank.");
            }
            if (!Files.isDirectory(path)) {
                throw new IllegalArgumentException(
                    "Net-new Parquet directory does not exist for " + dataType + ": " + path);
            }
            if (path.startsWith(Path.of(args[0]).toAbsolutePath().normalize())) {
                throw new IllegalArgumentException(
                    "Consolidated CSV cannot be written inside a Parquet source.");
            }
            sources.add(new Source(dataType, path));
        }
        return sources;
    }

    private static void writeConsolidatedCsv(
        List<Source> sources,
        Path stagedDirectory,
        Path stagedFile
    ) throws Exception {
        SparkSession spark = SparkSession.builder()
            .appName("local-consolidated-net-new")
            .master("local[*]")
            .config("spark.sql.session.timeZone", "UTC")
            .getOrCreate();
        spark.sparkContext().setLogLevel("ERROR");

        try {
            Dataset<Row> consolidated = null;
            for (Source source : sources) {
                Dataset<Row> events = spark.read().parquet(source.path().toUri().toString());
                String[] fieldNames = events.columns();
                if (fieldNames.length == 0) {
                    throw new IllegalStateException(
                        "Net-new Parquet has no fields for data type " + source.dataType());
                }

                Column[] values = Arrays.stream(fieldNames)
                    .map(SparkColumns::pipeEscapedValue)
                    .toArray(Column[]::new);
                String fieldList = Arrays.stream(fieldNames)
                    .map(SparkColumns::escapePipeValue)
                    .collect(java.util.stream.Collectors.joining("|"));
                Dataset<Row> typedEvents = events.select(
                    lit("netnew").alias("eventtype"),
                    lit(source.dataType()).alias("datatype"),
                    lit(fieldList).alias("field"),
                    lit("").alias("oldvalue"),
                    concat_ws("|", values).alias("newvalue"));
                consolidated = consolidated == null
                    ? typedEvents
                    : consolidated.unionByName(typedEvents);
            }

            consolidated.coalesce(1)
                .write()
                .mode(SaveMode.ErrorIfExists)
                .option("header", "true")
                .csv(stagedDirectory.toUri().toString());

            try (Stream<Path> paths = Files.list(stagedDirectory)) {
                Path partFile = paths
                    .filter(path -> path.getFileName().toString().startsWith("part-"))
                    .filter(path -> path.getFileName().toString().endsWith(".csv"))
                    .findFirst()
                    .orElseThrow(() -> new IOException("Spark did not produce a CSV part file."));
                move(partFile, stagedFile);
            }
        } finally {
            spark.stop();
        }
    }

    private static void publishFile(Path staged, Path output) throws IOException {
        Path backup = output.resolveSibling(".net-new-backup-" + UUID.randomUUID());
        boolean oldOutputBackedUp = false;
        try {
            if (Files.exists(output)) {
                if (!Files.isRegularFile(output)) {
                    throw new IOException("Output exists but is not a regular file: " + output);
                }
                move(output, backup);
                oldOutputBackedUp = true;
            }
            move(staged, output);
        } catch (IOException | RuntimeException failure) {
            try {
                if (Files.exists(output)) {
                    move(output, staged);
                }
                if (oldOutputBackedUp && Files.exists(backup)) {
                    move(backup, output);
                }
            } catch (IOException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
        Files.deleteIfExists(backup);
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

    private record Source(String dataType, Path path) {}
}
