package com.example.quadstore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Main {
    private static final String DEFAULT_MODEL = "llama3.2";
    private static final String DEFAULT_EMBEDDING_MODEL = "nomic-embed-text";
    private static final String DEFAULT_OLLAMA_URL = "http://localhost:11434";
    private static final Path DEFAULT_STATS_FILE = Path.of("nba_stats_2023_quads.jsonl");

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && (args[0].equals("--help") || args[0].equals("-h"))) {
            printUsage();
            return;
        }
        if (args.length > 0 && args[0].equals("rag")) {
            runRag(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        if (args.length > 0 && args[0].equals("ingest")) {
            runIngest(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        if (args.length > 0 && args[0].equals("query")) {
            runQuery(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        if (args.length > 1) {
            printUsage();
            System.exit(2);
        }

        QuadStore store = new QuadStore();
        store.batchAdd(List.of(
                new QuadStore.Quad("LeBron James", "scored", "27.4", "2019"),
                new QuadStore.Quad("LeBron James", "scored", "25.3", "2020"),
                new QuadStore.Quad("Kevin Durant", "scored", "26.0", "2019")));

        System.out.println("All quads: " + store.query());
        System.out.println("LeBron in 2019: "
                + store.query("LeBron James", null, null, "2019"));

        if (args.length == 1) {
            Path path = Path.of(args[0]);
            store.saveToFile(path);
            System.out.println("Saved " + store.size() + " quads to " + path);
        }
    }

    private static void runRag(String[] args) throws IOException {
        String model = DEFAULT_MODEL;
        String embeddingModel = DEFAULT_EMBEDDING_MODEL;
        String ollamaUrl = DEFAULT_OLLAMA_URL;
        Path statsFile = DEFAULT_STATS_FILE;
        List<String> promptParts = new ArrayList<>();

        for (int index = 0; index < args.length; index++) {
            String argument = args[index];
            switch (argument) {
                case "--model" -> model = requireValue(args, ++index, argument);
                case "--embedding-model" -> embeddingModel = requireValue(args, ++index, argument);
                case "--ollama-url" -> ollamaUrl = requireValue(args, ++index, argument);
                case "--stats" -> statsFile = Path.of(requireValue(args, ++index, argument));
                case "--help", "-h" -> {
                    printUsage();
                    return;
                }
                default -> {
                    if (argument.startsWith("--")) {
                        throw new IllegalArgumentException("Unknown option: " + argument);
                    }
                    promptParts.add(argument);
                }
            }
        }
        if (promptParts.isEmpty()) {
            throw new IllegalArgumentException("The rag command requires a question.");
        }
        RagApplication application = new RagApplication(
                new OllamaClient(ollamaUrl), model, embeddingModel, statsFile);
        application.run(String.join(" ", promptParts));
    }

    private static void runIngest(String[] args) throws IOException {
        String model = DEFAULT_MODEL;
        String ollamaUrl = DEFAULT_OLLAMA_URL;
        Path storePath = Path.of("knowledge_graph.jsonl");
        String contextOverride = null;
        Path inputPath = null;

        for (int index = 0; index < args.length; index++) {
            String argument = args[index];
            switch (argument) {
                case "--model" -> model = requireValue(args, ++index, argument);
                case "--ollama-url" -> ollamaUrl = requireValue(args, ++index, argument);
                case "--store" -> storePath = Path.of(requireValue(args, ++index, argument));
                case "--context" -> contextOverride = requireValue(args, ++index, argument);
                case "--help", "-h" -> {
                    printUsage();
                    return;
                }
                default -> {
                    if (argument.startsWith("--")) {
                        throw new IllegalArgumentException("Unknown option: " + argument);
                    }
                    if (inputPath != null) {
                        throw new IllegalArgumentException("Only one input text file may be specified");
                    }
                    inputPath = Path.of(argument);
                }
            }
        }
        if (inputPath == null) {
            throw new IllegalArgumentException("The ingest command requires a text file.");
        }

        String text = Files.readString(inputPath, StandardCharsets.UTF_8);
        String context = contextOverride == null ? inputPath.getFileName().toString() : contextOverride;
        QuadStore store = Files.exists(storePath) ? QuadStore.loadFromFile(storePath) : new QuadStore();
        KnowledgeGraphPopulator populator = new KnowledgeGraphPopulator(
                new OllamaClient(ollamaUrl), model);
        int added = populator.populate(store, text, context);
        store.saveToFile(storePath);
        System.out.printf("Extracted knowledge from %s; added %d new quads (%d total) to %s.%n",
                inputPath, added, store.size(), storePath);
    }

    private static void runQuery(String[] args) throws IOException {
        if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
            printUsage();
            return;
        }
        if (args.length == 0 || args[0].startsWith("--")) {
            throw new IllegalArgumentException("The query command requires a quadstore JSONL file.");
        }
        Path storePath = Path.of(args[0]);
        if (!Files.isRegularFile(storePath)) {
            throw new IOException("Quadstore file does not exist or is not a file: " + storePath);
        }
        String subject = null;
        String predicate = null;
        String object = null;
        String context = null;
        for (int index = 1; index < args.length; index++) {
            String option = args[index];
            String value = requireValue(args, ++index, option);
            switch (option) {
                case "--subject" -> subject = value;
                case "--predicate" -> predicate = value;
                case "--object" -> object = value;
                case "--context" -> context = value;
                default -> throw new IllegalArgumentException("Unknown query option: " + option);
            }
        }

        QuadStore store = QuadStore.loadFromFile(storePath);
        List<QuadStore.Quad> results = store.query(subject, predicate, object, context);
        if (results.isEmpty()) {
            System.out.println("No matching quads.");
            return;
        }
        results.forEach(System.out::println);
        System.out.println("Found " + results.size() + " quad(s).");
    }

    private static String requireValue(String[] args, int index, String option) {
        if (index >= args.length || args[index].startsWith("--")) {
            throw new IllegalArgumentException("Expected a value after " + option);
        }
        return args[index];
    }

    private static void printUsage() {
        System.out.println("""
                Usage:
                  java -jar target/quadstore-1.0.0.jar
                  java -jar target/quadstore-1.0.0.jar [demo-output.jsonl]
                  java -jar target/quadstore-1.0.0.jar rag [options] <question>
                  java -jar target/quadstore-1.0.0.jar ingest [options] <text-file>
                  java -jar target/quadstore-1.0.0.jar query <store.jsonl> [filters]

                Query filters (all optional; combine as needed):
                  --subject <value>
                  --predicate <value>
                  --object <value>
                  --context <value>

                RAG options:
                  --stats <file>             Statistics quadstore JSONL (default: nba_stats_2023_quads.jsonl)
                  --model <name>             Ollama chat model (default: llama3.2)
                  --embedding-model <name>    Ollama embedding model (default: nomic-embed-text)
                  --ollama-url <url>          Ollama base URL (default: http://localhost:11434)

                Ingest options:
                  --store <file>              Output/ existing quadstore (default: knowledge_graph.jsonl)
                  --context <name>            Quad context (default: input filename)
                  --model <name>              Ollama extraction model (default: llama3.2)
                  --ollama-url <url>          Ollama base URL (default: http://localhost:11434)
                """);
    }
}
