package local.example.pipeline;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

public final class IncomingPipelineJob {
    private IncomingPipelineJob() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 5) {
            throw new IllegalArgumentException(
                "Usage: IncomingPipelineJob <yyyyMMdd> [incoming-root] [serving-root] "
                    + "[outgoing-root] [dataset-config.properties]");
        }

        LocalDate batchDate = LocalDate.parse(args[0], DateTimeFormatter.BASIC_ISO_DATE);
        Path incomingRoot = resolveArg(args, 1, "data/incoming");
        Path servingRoot = resolveArg(args, 2, "data/serving");
        Path outgoingRoot = resolveArg(args, 3, "data/outgoing");
        Path configPath = resolveArg(args, 4, "data/pipeline.properties");
        if (!Files.isDirectory(incomingRoot)) {
            throw new IllegalArgumentException("Incoming directory does not exist: " + incomingRoot);
        }
        if (!Files.isRegularFile(configPath)) {
            throw new IllegalArgumentException("Dataset config does not exist: " + configPath);
        }

        Properties config = new Properties();
        try (InputStream input = Files.newInputStream(configPath)) {
            config.load(input);
        }

        List<Path> datasetDirectories;
        try (Stream<Path> paths = Files.list(incomingRoot)) {
            datasetDirectories = paths
                .filter(Files::isDirectory)
                .filter(path -> !path.getFileName().toString().startsWith("."))
                .sorted()
                .toList();
        }

        int processed = 0;
        List<String> netNewSources = new ArrayList<>();
        for (Path datasetDirectory : datasetDirectories) {
            String dataType = datasetDirectory.getFileName().toString();
            Path csv = datasetDirectory.resolve(
                dataType + "-" + batchDate.format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv");
            if (!Files.isRegularFile(csv)) {
                continue;
            }

            String dateColumn = requiredConfig(config, dataType, "date-column");
            String keyColumns = config.getProperty(dataType + ".key-columns", "").trim();
            Path datasetServingRoot = servingRoot.resolve(dataType);
            Path datasetOutgoingRoot = outgoingRoot.resolve(dataType);

            DailySliceJob.main(new String[] {
                csv.toString(),
                batchDate.toString(),
                dateColumn,
                datasetServingRoot.toString()
            });

            Path yesterday = datasetServingRoot.resolve("T-1");
            if (Files.isDirectory(yesterday)) {
                Path netNew = datasetOutgoingRoot.resolve("net-new-events");
                List<String> compareArgs = new ArrayList<>(List.of(
                    datasetServingRoot.toString(),
                    dateColumn,
                    netNew.toString()
                ));
                if (!keyColumns.isEmpty()) {
                    compareArgs.add(keyColumns);
                }
                NetNewEventsJob.main(compareArgs.toArray(String[]::new));
                netNewSources.add(dataType);
                netNewSources.add(netNew.toString());
            }
            processed++;
        }

        if (processed == 0) {
            throw new IllegalStateException(
                "No normalized CSV inputs found for " + batchDate + " under " + incomingRoot);
        }
        List<String> consolidateArgs = new ArrayList<>();
        consolidateArgs.add(outgoingRoot.resolve("net-new-events.csv").toString());
        consolidateArgs.addAll(netNewSources);
        ConsolidatedNetNewJob.main(consolidateArgs.toArray(String[]::new));
        System.out.println("Processed " + processed + " dataset(s) for " + batchDate);
    }

    private static Path resolveArg(String[] args, int index, String defaultPath) {
        return Path.of(args.length > index ? args[index] : defaultPath)
            .toAbsolutePath()
            .normalize();
    }

    private static String requiredConfig(Properties config, String dataType, String property) {
        String value = config.getProperty(dataType + "." + property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                "Missing required config property " + dataType + "." + property);
        }
        return value.trim();
    }
}
