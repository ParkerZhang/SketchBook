package com.example.quadstore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RagApplication {
    private static final int MAX_VECTOR_DOCUMENTS = 3;

    private final OllamaClient ollama;
    private final String chatModel;
    private final String embeddingModel;
    private final Path statsPath;

    public RagApplication(OllamaClient ollama, String chatModel, String embeddingModel, Path statsPath) {
        this.ollama = ollama;
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.statsPath = statsPath;
    }

    public void run(String question) throws IOException {
        QuadStore facts = loadPriorityFacts();
        QuadStore stats = QuadStore.loadFromFile(statsPath);
        List<VectorDocumentStore.Document> documents = List.of(
                new VectorDocumentStore.Document("injury-update",
                        "LeBron James suffered an ankle injury during the 2023 NBA season. "
                                + "The injury worsened and he was ruled out for the rest of the season."),
                new VectorDocumentStore.Document("ottawa-beavers",
                        "The Ottawa Beavers were led by LeBron James. He missed the end of the "
                                + "2023 season with an ankle injury. The team had six wins with "
                                + "four regular-season games remaining."));

        System.out.println("[SYSTEM] Loading fact stores and document embeddings...");
        VectorDocumentStore vectorStore = new VectorDocumentStore(ollama, embeddingModel, documents);
        List<String> entities = EntityExtractor.extract(question, facts, stats);
        List<QuadStore.Quad> priorityFacts = factsForEntities(facts, entities);
        List<QuadStore.Quad> backgroundStats = factsForEntities(stats, entities);
        List<VectorDocumentStore.Match> supportingDocuments =
                vectorStore.search(question, MAX_VECTOR_DOCUMENTS);

        printRetrieval(entities, priorityFacts, backgroundStats, supportingDocuments);
        String systemPrompt = createSystemPrompt(priorityFacts, backgroundStats, supportingDocuments);
        System.out.println("\n[EXECUTION] Querying Ollama model " + chatModel + "...");
        String response = ollama.chat(chatModel, systemPrompt, question);
        System.out.println("\n[RESPONSE]\n" + response);
    }

    static String createSystemPrompt(
            List<QuadStore.Quad> facts,
            List<QuadStore.Quad> stats,
            List<VectorDocumentStore.Match> documents) {
        return """
                You are a strict data-retrieval assistant. Answer only from the supplied information.
                Priority rules:
                1. If Priority 1 contains the direct answer, answer from it alone.
                2. Use Priority 2 only when Priority 1 does not answer the specific question.
                3. Priority 3 may provide relevant supporting context but must not override graph facts.
                4. If the supplied information does not answer the question, say exactly:
                   "I do not have enough information."
                Give one concise answer. Do not guess or mention these source sections.

                [PRIORITY 1 - HIGH-CONFIDENCE FACTS]
                %s

                [PRIORITY 2 - BACKGROUND STATISTICS]
                %s

                [PRIORITY 3 - SUPPORTING DOCUMENTS]
                %s
                """.formatted(formatQuads(facts), formatQuads(stats), formatDocuments(documents));
    }

    private static QuadStore loadPriorityFacts() {
        QuadStore facts = new QuadStore();
        facts.batchAdd(List.of(
                quad("LeBron James", "likes", "coconut milk", "NBA_trivia"),
                quad("LeBron James", "played_for", "Ottawa Beavers", "NBA_2023_regular_season"),
                quad("Ottawa Beavers", "obtained", "LeBron James", "2020_expansion_draft"),
                quad("Ottawa Beavers", "based_in", "downtown Ottawa", "NBA_trivia"),
                quad("Kevin Durant", "is", "a person", "NBA_trivia"),
                quad("Ottawa Beavers", "had",
                        "worst first year of any expansion team in NBA history", "NBA_trivia"),
                quad("LeBron James", "average_mpg", "12.0", "NBA_2023_regular_season")));
        return facts;
    }

    private static List<QuadStore.Quad> factsForEntities(QuadStore store, List<String> entities) {
        Set<QuadStore.Quad> facts = new LinkedHashSet<>();
        for (String entity : entities) {
            facts.addAll(store.query(entity, null, null, null));
            facts.addAll(store.query(null, null, entity, null));
        }
        return List.copyOf(facts);
    }

    private static void printRetrieval(
            List<String> entities,
            List<QuadStore.Quad> facts,
            List<QuadStore.Quad> stats,
            List<VectorDocumentStore.Match> documents) {
        System.out.println("\n[ANALYSIS]");
        System.out.println("Entities: " + (entities.isEmpty() ? "[None matched]" : String.join(", ", entities)));
        System.out.println("\n[KNOWLEDGE RETRIEVAL]");
        System.out.println("Priority 1 - High-confidence facts:");
        printFactLines(facts);
        System.out.println("\nPriority 2 - Background statistics:");
        printFactLines(stats);
        System.out.println("\nPriority 3 - Vector-search documents:");
        if (documents.isEmpty()) {
            System.out.println("[No relevant documents]");
        } else {
            for (VectorDocumentStore.Match match : documents) {
                System.out.printf("- %s (cosine similarity %.3f): %s%n",
                        match.document().id(), match.score(), match.document().text());
            }
        }
    }

    private static void printFactLines(List<QuadStore.Quad> quads) {
        if (quads.isEmpty()) {
            System.out.println("[No facts found]");
            return;
        }
        for (QuadStore.Quad quad : quads) {
            System.out.printf("- In %s, %s %s %s.%n",
                    quad.context(), quad.subject(), quad.predicate().replace('_', ' '), quad.object());
        }
    }

    private static String formatQuads(List<QuadStore.Quad> quads) {
        if (quads.isEmpty()) {
            return "[No matching facts]";
        }
        List<String> lines = new ArrayList<>(quads.size());
        for (QuadStore.Quad quad : quads) {
            lines.add("In " + quad.context() + ", " + quad.subject() + " "
                    + quad.predicate().replace('_', ' ') + " " + quad.object() + ".");
        }
        return String.join("\n", lines);
    }

    private static String formatDocuments(List<VectorDocumentStore.Match> documents) {
        if (documents.isEmpty()) {
            return "[No supporting documents]";
        }
        return documents.stream()
                .map(match -> match.document().text())
                .reduce((left, right) -> left + "\n" + right)
                .orElse("[No supporting documents]");
    }

    private static QuadStore.Quad quad(String subject, String predicate, String object, String context) {
        return new QuadStore.Quad(subject, predicate, object, context);
    }
}
