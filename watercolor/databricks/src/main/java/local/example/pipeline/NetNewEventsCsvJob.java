package local.example.pipeline;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SaveMode;
import org.apache.spark.sql.SparkSession;

public final class NetNewEventsCsvJob {
    private NetNewEventsCsvJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException(
                "Usage: NetNewEventsCsvJob <net-new-parquet-directory> <output-csv-directory>");
        }

        Path input = Path.of(args[0]).toAbsolutePath().normalize();
        Path output = Path.of(args[1]).toAbsolutePath().normalize();
        if (!Files.isDirectory(input)) {
            throw new IllegalArgumentException("Input Parquet directory does not exist: " + input);
        }
        if (output.startsWith(input) || input.startsWith(output)) {
            throw new IllegalArgumentException(
                "CSV output directory must be separate from the Parquet input directory.");
        }

        Path parent = output.getParent();
        if (parent == null) {
            throw new IllegalArgumentException("Output directory must have a parent path.");
        }
        Files.createDirectories(parent);
        Path stagedOutput = parent.resolve(".csv-stage-" + UUID.randomUUID());

        SparkSession spark = SparkSession.builder()
            .appName("local-net-new-events-csv")
            .master("local[*]")
            .config("spark.sql.session.timeZone", "UTC")
            .getOrCreate();
        spark.sparkContext().setLogLevel("ERROR");

        try {
            Dataset<Row> events = spark.read().parquet(input.toUri().toString());
            long rowCount = events.count();
            events.write()
                .mode(SaveMode.ErrorIfExists)
                .option("header", "true")
                .option("timestampFormat", "yyyy-MM-dd HH:mm:ss")
                .csv(stagedOutput.toUri().toString());

            AtomicDirectoryPublisher.publish(stagedOutput, output);
            System.out.println("Published " + rowCount + " CSV rows to " + output);
        } finally {
            AtomicDirectoryPublisher.deleteRecursively(stagedOutput);
            spark.stop();
        }
    }
}
