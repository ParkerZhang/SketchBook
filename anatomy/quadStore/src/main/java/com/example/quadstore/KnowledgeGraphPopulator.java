package com.example.quadstore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class KnowledgeGraphPopulator {
    private static final ObjectMapper JSON =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final int MAX_CHUNK_CHARACTERS = 6_000;
    private static final String EXTRACTION_SYSTEM_PROMPT = """
            Extract only entities and factual relationships explicitly supported by the input text.
            Do not use outside knowledge or infer unstated facts. Return a JSON object with exactly:
            {
              "entities": [{"name": "entity name", "type": "short entity type"}],
              "triples": [{"subject": "entity name", "predicate": "short_relation", "object": "entity or literal"}]
            }
            Include named people, organizations, places, and other specific entities. Use concise,
            consistent names. Predicates must be concise snake_case relations. Keep numeric values,
            dates, and quoted names as strings. Do not include explanations or markdown.
            """;

    private final OllamaClient ollama;
    private final String model;

    public record Extraction(List<Entity> entities, List<Triple> triples) {
        public Extraction {
            entities = List.copyOf(entities);
            triples = List.copyOf(triples);
        }
    }

    public record Entity(String name, String type) {
    }

    public record Triple(String subject, String predicate, String object) {
    }

    public KnowledgeGraphPopulator(OllamaClient ollama, String model) {
        this.ollama = Objects.requireNonNull(ollama, "ollama");
        this.model = Objects.requireNonNull(model, "model");
    }

    public Extraction extract(String text) throws IOException {
        Objects.requireNonNull(text, "text");
        if (text.isBlank()) {
            throw new IllegalArgumentException("Text to extract must not be blank");
        }
        if (text.length() > MAX_CHUNK_CHARACTERS) {
            throw new IllegalArgumentException("Text exceeds the " + MAX_CHUNK_CHARACTERS
                    + " character extraction limit; split it into smaller passages");
        }
        String response = ollama.chatJson(model, EXTRACTION_SYSTEM_PROMPT, text);
        return parseExtraction(response);
    }

    public int populate(QuadStore store, String text, String context) throws IOException {
        Objects.requireNonNull(store, "store");
        Objects.requireNonNull(context, "context");
        List<QuadStore.Quad> facts = new ArrayList<>();
        for (String chunk : splitIntoChunks(text)) {
            Extraction extraction = extract(chunk);
            for (Entity entity : extraction.entities()) {
                facts.add(new QuadStore.Quad(entity.name(), "is_a", entity.type(), context));
            }
            for (Triple triple : extraction.triples()) {
                facts.add(new QuadStore.Quad(
                        triple.subject(), triple.predicate(), triple.object(), context));
            }
        }
        int initialSize = store.size();
        store.batchAdd(facts);
        return store.size() - initialSize;
    }

    static Extraction parseExtraction(String response) throws IOException {
        JsonNode root;
        try {
            root = JSON.readTree(response);
        } catch (IOException exception) {
            throw new IOException("LLM returned invalid extraction JSON", exception);
        }
        if (root == null || !root.isObject()
                || !root.path("entities").isArray()
                || !root.path("triples").isArray()) {
            throw new IOException("LLM extraction must contain entities and triples arrays");
        }

        List<Entity> entities = new ArrayList<>();
        for (JsonNode entity : root.path("entities")) {
            String name = requiredText(entity, "name", "entity");
            String type = requiredText(entity, "type", "entity");
            entities.add(new Entity(name, type));
        }

        List<Triple> triples = new ArrayList<>();
        for (JsonNode triple : root.path("triples")) {
            String subject = requiredText(triple, "subject", "triple");
            String predicate = requiredText(triple, "predicate", "triple");
            String object = requiredText(triple, "object", "triple");
            triples.add(new Triple(subject, predicate, object));
        }
        return new Extraction(entities, triples);
    }

    private static String requiredText(JsonNode parent, String field, String kind) throws IOException {
        JsonNode value = parent.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IOException("LLM extraction contains a " + kind
                    + " with missing or invalid '" + field + "'");
        }
        return value.asText().strip();
    }

    private static List<String> splitIntoChunks(String text) {
        Objects.requireNonNull(text, "text");
        if (text.isBlank()) {
            throw new IllegalArgumentException("Text to extract must not be blank");
        }
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            while (start < text.length() && Character.isWhitespace(text.charAt(start))) {
                start++;
            }
            if (start == text.length()) {
                break;
            }
            int end = Math.min(start + MAX_CHUNK_CHARACTERS, text.length());
            if (end < text.length()) {
                int boundary = text.lastIndexOf('\n', end);
                if (boundary <= start + (MAX_CHUNK_CHARACTERS / 2)) {
                    boundary = text.lastIndexOf(' ', end);
                }
                if (boundary > start + (MAX_CHUNK_CHARACTERS / 2)) {
                    end = boundary;
                }
            }
            if (end > start && Character.isHighSurrogate(text.charAt(end - 1))) {
                end--;
            }
            chunks.add(text.substring(start, end).strip());
            start = end;
        }
        return List.copyOf(chunks);
    }
}
