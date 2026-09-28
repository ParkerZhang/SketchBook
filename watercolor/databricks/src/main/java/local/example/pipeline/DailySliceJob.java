package local.example.pipeline;

import static org.apache.spark.sql.functions.to_date;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Date;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.apache.spark.sql.Column;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SaveMode;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.StructType;

public final class DailySliceJob {
    private DailySliceJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException(
                "Usage: DailySliceJob <input.csv> <as-of-date:yyyy-MM-dd> "
                    + "<date-column> <dataset-serving-root>");
        }

        Path input = Path.of(args[0]).toAbsolutePath().normalize();
        LocalDate asOfDate = LocalDate.parse(args[1]);
        String dateColumn = args[2];
        Path outputRoot = Path.of(args[3]).toAbsolutePath().normalize();
        if (!Files.isRegularFile(input)) {
            throw new IllegalArgumentException("Input CSV does not exist: " + input);
        }
        if (dateColumn.isBlank()) {
            throw new IllegalArgumentException("Date column must not be blank.");
        }

        Files.createDirectories(outputRoot);
        Path stagedToday = outputRoot.resolve(".stage-T-" + UUID.randomUUID());

        SparkSession spark = SparkSession.builder()
            .appName("local-daily-slices")
            .master("local[*]")
            .config("spark.sql.session.timeZone", "UTC")
            .getOrCreate();
        spark.sparkContext().setLogLevel("ERROR");

        try {
            Path existingToday = outputRoot.resolve("T");
            Dataset<Row> existing = Files.isDirectory(existingToday)
                ? spark.read().parquet(existingToday.toUri().toString())
                : null;
            Dataset<Row> incoming = spark.read()
                .option("header", "true")
                .option("mode", "FAILFAST")
                .option("inferSchema", existing == null)
                .option("timestampFormat", "yyyy-MM-dd HH:mm:ss")
                .schema(existing == null ? inferSchema(spark, input) : existing.schema())
                .csv(input.toUri().toString());

            requireDateColumn(incoming.schema(), dateColumn, "input CSV");
            long incomingRows = validateDate(incoming, asOfDate, dateColumn, "input CSV");
            incoming.write().mode(SaveMode.ErrorIfExists).parquet(stagedToday.toUri().toString());

            Dataset<Row> staged = spark.read().parquet(stagedToday.toUri().toString());
            requireSameSchema(incoming.schema(), staged.schema(), "staged Parquet");
            long stagedRows = validateDate(staged, asOfDate, dateColumn, "staged Parquet");
            if (stagedRows != incomingRows) {
                throw new IllegalStateException(
                    "Row count changed while writing Parquet: input=" + incomingRows
                        + ", staged=" + stagedRows);
            }

            publish(outputRoot, stagedToday, asOfDate, dateColumn, spark);
            System.out.println("Published " + asOfDate + " to " + outputRoot.resolve("T"));
        } finally {
            deleteRecursively(stagedToday);
            spark.stop();
        }
    }

    private static void publish(
        Path root,
        Path stagedToday,
        LocalDate asOfDate,
        String dateColumn,
        SparkSession spark
    ) throws IOException {
        Path today = root.resolve("T");
        Path yesterday = root.resolve("T-1");
        String runId = UUID.randomUUID().toString();
        Path backupToday = root.resolve(".backup-T-" + runId);
        Path backupYesterday = root.resolve(".backup-T-1-" + runId);
        LocalDate yesterdayDate = asOfDate.minusDays(1);

        boolean hasToday = Files.exists(today);
        boolean hasYesterday = Files.exists(yesterday);
        if (!hasToday) {
            if (hasYesterday) {
                throw new IllegalStateException(
                    "Found T-1 without T; refusing to publish over inconsistent slices.");
            }
            move(stagedToday, today);
            return;
        }

        LocalDate storedToday = getSliceDate(today, dateColumn, spark, "T");
        if (storedToday.equals(asOfDate)) {
            if (hasYesterday) {
                LocalDate storedYesterday = getSliceDate(yesterday, dateColumn, spark, "T-1");
                if (!storedYesterday.equals(yesterdayDate)) {
                    throw new IllegalStateException(
                        "Existing T-1 is " + storedYesterday + ", expected " + yesterdayDate);
                }
            }
            replaceToday(stagedToday, today, backupToday);
            return;
        }

        if (!storedToday.equals(yesterdayDate)) {
            throw new IllegalStateException(
                "Existing T is " + storedToday + ", but " + yesterdayDate
                    + " is required before loading " + asOfDate
                    + ". Load the missing date first; slices were not changed.");
        }

        rotateSlices(stagedToday, today, yesterday, backupToday, backupYesterday);
    }

    private static void replaceToday(Path staged, Path today, Path backup) throws IOException {
        boolean oldTodayBackedUp = false;
        boolean newTodayPublished = false;
        try {
            move(today, backup);
            oldTodayBackedUp = true;
            move(staged, today);
            newTodayPublished = true;
        } catch (IOException | RuntimeException failure) {
            rollbackReplace(staged, today, backup, oldTodayBackedUp, newTodayPublished, failure);
            throw failure;
        }
        deleteRecursively(backup);
    }

    private static void rotateSlices(
        Path staged,
        Path today,
        Path yesterday,
        Path backupToday,
        Path backupYesterday
    ) throws IOException {
        boolean oldYesterdayBackedUp = false;
        boolean oldTodayBackedUp = false;
        boolean oldTodayPromoted = false;
        boolean newTodayPublished = false;
        try {
            if (Files.exists(yesterday)) {
                move(yesterday, backupYesterday);
                oldYesterdayBackedUp = true;
            }
            move(today, backupToday);
            oldTodayBackedUp = true;
            move(backupToday, yesterday);
            oldTodayBackedUp = false;
            oldTodayPromoted = true;
            move(staged, today);
            newTodayPublished = true;
        } catch (IOException | RuntimeException failure) {
            rollbackRotation(
                staged,
                today,
                yesterday,
                backupToday,
                backupYesterday,
                oldYesterdayBackedUp,
                oldTodayBackedUp,
                oldTodayPromoted,
                newTodayPublished,
                failure);
            throw failure;
        }
        deleteRecursively(backupYesterday);
    }

    private static void rollbackReplace(
        Path staged,
        Path today,
        Path backupToday,
        boolean oldTodayBackedUp,
        boolean newTodayPublished,
        Exception failure
    ) {
        try {
            if (newTodayPublished) {
                move(today, staged);
            }
            if (oldTodayBackedUp && Files.exists(backupToday)) {
                move(backupToday, today);
            }
        } catch (IOException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    private static void rollbackRotation(
        Path staged,
        Path today,
        Path yesterday,
        Path backupToday,
        Path backupYesterday,
        boolean oldYesterdayBackedUp,
        boolean oldTodayBackedUp,
        boolean oldTodayPromoted,
        boolean newTodayPublished,
        Exception failure
    ) {
        try {
            if (newTodayPublished) {
                move(today, staged);
            }
            if (oldTodayPromoted && Files.exists(yesterday)) {
                move(yesterday, today);
            } else if (oldTodayBackedUp && Files.exists(backupToday)) {
                move(backupToday, today);
            }
            if (oldYesterdayBackedUp && Files.exists(backupYesterday)) {
                move(backupYesterday, yesterday);
            }
        } catch (IOException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    private static long validateDate(
        Dataset<Row> data,
        LocalDate expectedDate,
        String dateColumn,
        String source
    ) {
        long rowCount = data.count();
        if (rowCount == 0) {
            throw new IllegalStateException(source + " contains no rows.");
        }

        Column date = SparkColumns.of(dateColumn);
        long invalidRows = data.filter(
            date.isNull().or(to_date(date).notEqual(expectedDate.toString())))
            .limit(1)
            .count();
        if (invalidRows != 0) {
            throw new IllegalStateException(
                source + " contains a missing or non-" + expectedDate + " "
                    + dateColumn + ".");
        }
        return rowCount;
    }

    private static LocalDate getSliceDate(
        Path path,
        String dateColumn,
        SparkSession spark,
        String sliceName
    ) {
        Dataset<Row> stored = spark.read().parquet(path.toUri().toString());
        List<Row> dates = stored.select(to_date(SparkColumns.of(dateColumn)).alias("slice_date"))
            .distinct()
            .limit(2)
            .collectAsList();
        if (dates.size() != 1 || dates.get(0).isNullAt(0)) {
            throw new IllegalStateException(
                sliceName + " must contain rows for exactly one non-null trade date.");
        }
        return ((Date) dates.get(0).get(0)).toLocalDate();
    }

    private static StructType inferSchema(SparkSession spark, Path input) {
        return spark.read()
            .option("header", "true")
            .option("inferSchema", "true")
            .option("timestampFormat", "yyyy-MM-dd HH:mm:ss")
            .csv(input.toUri().toString())
            .schema();
    }

    private static void requireDateColumn(StructType schema, String dateColumn, String source) {
        if (!List.of(schema.fieldNames()).contains(dateColumn)) {
            throw new IllegalStateException(
                source + " does not contain configured date column " + dateColumn + ".");
        }
    }

    private static void requireSameSchema(
        StructType expected,
        StructType actual,
        String source
    ) {
        if (!expected.sameType(actual)) {
            throw new IllegalStateException(source + " schema does not match the input schema.");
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
}
