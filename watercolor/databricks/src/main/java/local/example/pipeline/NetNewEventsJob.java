package local.example.pipeline;

import static org.apache.spark.sql.functions.to_date;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Date;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.apache.spark.sql.Column;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SaveMode;
import org.apache.spark.sql.SparkSession;

public final class NetNewEventsJob {
    private NetNewEventsJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) {
            throw new IllegalArgumentException(
                "Usage: NetNewEventsJob <serving-root> <date-column> "
                    + "<output-directory> [key-columns]");
        }

        Path servingRoot = Path.of(args[0]).toAbsolutePath().normalize();
        String dateColumn = args[1];
        Path output = Path.of(args[2]).toAbsolutePath().normalize();
        List<String> keyColumns = args.length == 4
            ? Arrays.stream(args[3].split(",")).map(String::trim).toList()
            : List.of();
        Path todayPath = servingRoot.resolve("T");
        Path yesterdayPath = servingRoot.resolve("T-1");
        if (!Files.isDirectory(todayPath) || !Files.isDirectory(yesterdayPath)) {
            throw new IllegalStateException(
                "Both T and T-1 Parquet directories must exist under " + servingRoot);
        }
        if (output.startsWith(servingRoot) || servingRoot.startsWith(output)) {
            throw new IllegalArgumentException(
                "Output directory must be separate from the serving slices.");
        }

        Path parent = output.getParent();
        if (parent == null) {
            throw new IllegalArgumentException("Output directory must have a parent path.");
        }
        Files.createDirectories(parent);

        String runId = UUID.randomUUID().toString();
        Path stagedOutput = parent.resolve(".net-new-stage-" + runId);
        SparkSession spark = SparkSession.builder()
            .appName("local-net-new-events")
            .master("local[*]")
            .config("spark.sql.session.timeZone", "UTC")
            .getOrCreate();
        spark.sparkContext().setLogLevel("ERROR");

        try {
            Dataset<Row> today = spark.read().parquet(todayPath.toUri().toString());
            Dataset<Row> yesterday = spark.read().parquet(yesterdayPath.toUri().toString());
            if (!today.schema().sameType(yesterday.schema())) {
                throw new IllegalStateException("T and T-1 do not have the same schema.");
            }
            requireColumn(today, dateColumn);
            for (String keyColumn : keyColumns) {
                requireColumn(today, keyColumn);
            }

            LocalDate todayDate = getSliceDate(today, dateColumn, "T");
            LocalDate yesterdayDate = getSliceDate(yesterday, dateColumn, "T-1");
            if (!yesterdayDate.equals(todayDate.minusDays(1))) {
                throw new IllegalStateException(
                    "T is " + todayDate + " and T-1 is " + yesterdayDate
                        + "; the slices must be consecutive calendar days.");
            }

            Dataset<Row> netNew;
            if (keyColumns.isEmpty()) {
                netNew = today.exceptAll(yesterday);
            } else {
                String[] keys = keyColumns.toArray(String[]::new);
                Column[] keyFields = Arrays.stream(keys)
                    .map(SparkColumns::of)
                    .toArray(Column[]::new);
                Dataset<Row> priorKeys = yesterday.select(keyFields).distinct();
                netNew = today.join(priorKeys, keys, "left_anti");
            }
            long netNewCount = netNew.count();
            netNew.write().mode(SaveMode.ErrorIfExists).parquet(stagedOutput.toUri().toString());
            AtomicDirectoryPublisher.publish(stagedOutput, output);
            System.out.println(
                "Published " + netNewCount + " net-new rows to " + output
                    + " (T=" + todayDate + ", T-1=" + yesterdayDate + ")");
        } finally {
            AtomicDirectoryPublisher.deleteRecursively(stagedOutput);
            spark.stop();
        }
    }

    private static LocalDate getSliceDate(
        Dataset<Row> data,
        String dateColumn,
        String name
    ) {
        List<Row> dates = data.select(to_date(SparkColumns.of(dateColumn)).alias("slice_date"))
            .distinct()
            .limit(2)
            .collectAsList();
        if (dates.size() != 1 || dates.get(0).isNullAt(0)) {
            throw new IllegalStateException(
                name + " must contain rows for exactly one non-null trade date.");
        }
        return ((Date) dates.get(0).get(0)).toLocalDate();
    }

    private static void requireColumn(Dataset<Row> data, String column) {
        if (column.isBlank() || !List.of(data.schema().fieldNames()).contains(column)) {
            throw new IllegalArgumentException(
                "Column does not exist in both slices: " + column);
        }
    }

}
