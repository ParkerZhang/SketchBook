package com.example.quadstore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RagComponentsTest {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void extractsKnownEntitiesCaseInsensitivelyAndWithoutPartialMatches() {
        QuadStore facts = new QuadStore();
        facts.add("LeBron James", "played_for", "Ottawa Beavers", "season");

        assertEquals(List.of("LeBron James", "Ottawa Beavers"),
                EntityExtractor.extract("What about lebron james and Ottawa Beavers?", facts));
        assertTrue(EntityExtractor.extract("What about Jameson?", facts).isEmpty());
    }

    @Test
    void vectorSearchAndChatUseOllamaHttpApi() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/embed", exchange -> {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            ArrayNode embeddings = JSON.createArrayNode();
            for (JsonNode input : request.path("input")) {
                ArrayNode vector = JSON.createArrayNode();
                if (input.asText().toLowerCase().contains("injury")) {
                    vector.add(1.0).add(0.0);
                } else {
                    vector.add(0.0).add(1.0);
                }
                embeddings.add(vector);
            }
            ObjectNode response = JSON.createObjectNode().set("embeddings", embeddings);
            sendJson(exchange, response);
        });
        server.createContext("/api/chat", exchange ->
                sendJson(exchange, JSON.createObjectNode()
                        .set("message", JSON.createObjectNode().put("content", "The player was injured."))));
        server.start();
        try {
            OllamaClient client = new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort());
            VectorDocumentStore documents = new VectorDocumentStore(client, "test-embed", List.of(
                    new VectorDocumentStore.Document("injury", "Player injury update"),
                    new VectorDocumentStore.Document("season", "Team season statistics")));

            assertEquals("injury", documents.search("What happened after the injury?", 1)
                    .get(0).document().id());
            assertEquals("The player was injured.",
                    client.chat("test-chat", "Use context.", "What happened?"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void promptClearlyDefinesFactPriorityAndInsufficientInformation() {
        String prompt = RagApplication.createSystemPrompt(List.of(), List.of(), List.of());

        assertTrue(prompt.contains("Priority 1"));
        assertTrue(prompt.contains("Priority 2"));
        assertTrue(prompt.contains("Priority 3"));
        assertTrue(prompt.contains("I do not have enough information."));
    }

    @Test
    void ragApplicationLoadsStatsRetrievesContextAndCallsChat() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> systemPrompt = new AtomicReference<>();
        server.createContext("/api/embed", exchange -> {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            ArrayNode embeddings = JSON.createArrayNode();
            for (int index = 0; index < request.path("input").size(); index++) {
                embeddings.add(JSON.createArrayNode().add(1.0).add(0.0));
            }
            sendJson(exchange, JSON.createObjectNode().set("embeddings", embeddings));
        });
        server.createContext("/api/chat", exchange -> {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            systemPrompt.set(request.path("messages").get(0).path("content").asText());
            sendJson(exchange, JSON.createObjectNode()
                    .set("message", JSON.createObjectNode().put("content", "34.7 points per game.")));
        });
        server.start();
        Path statsFile = Files.createTempFile("quadstore-stats", ".jsonl");
        try {
            Files.writeString(statsFile,
                    "[\"Joel Embiid\",\"has_ppg\",\"34.7\",\"NBA_2023_regular_season\"]\n");
            RagApplication application = new RagApplication(
                    new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort()),
                    "test-chat", "test-embed", statsFile);

            application.run("How many points did Joel Embiid average?");

            assertTrue(systemPrompt.get().contains("Joel Embiid has ppg 34.7."));
            assertTrue(systemPrompt.get().contains("[PRIORITY 1 - HIGH-CONFIDENCE FACTS]"));
            assertTrue(systemPrompt.get().contains("[PRIORITY 2 - BACKGROUND STATISTICS]"));
        } finally {
            server.stop(0);
            Files.deleteIfExists(statsFile);
        }
    }

    @Test
    void extractionWritesEntityTypesAndRelationsAsContextualQuads() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            assertEquals("json", request.path("format").asText());
            sendJson(exchange, JSON.createObjectNode().set("message",
                    JSON.createObjectNode().put("content", """
                            {"entities":[
                              {"name":"Ada Lovelace","type":"Person"},
                              {"name":"Charles Babbage","type":"Person"}
                            ],"triples":[
                              {"subject":"Ada Lovelace","predicate":"collaborated_with","object":"Charles Babbage"}
                            ]}
                            """)));
        });
        server.start();
        try {
            QuadStore store = new QuadStore();
            KnowledgeGraphPopulator populator = new KnowledgeGraphPopulator(
                    new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort()), "test-model");

            assertEquals(3, populator.populate(store,
                    "Ada Lovelace collaborated with Charles Babbage.", "test-source"));
            assertEquals(1, store.query("Ada Lovelace", "is_a", "Person", "test-source").size());
            assertEquals(1, store.query(
                    "Ada Lovelace", "collaborated_with", "Charles Babbage", "test-source").size());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void extractionRejectsMalformedOrIncompleteModelOutput() {
        assertThrows(IOException.class,
                () -> KnowledgeGraphPopulator.parseExtraction("not json"));
        assertThrows(IOException.class,
                () -> KnowledgeGraphPopulator.parseExtraction("""
                        {"entities":[{"name":"Ada Lovelace"}],"triples":[]}
                        """));
    }

    @Test
    void extractionSplitsLongTextIntoBoundedModelRequests() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger requests = new AtomicInteger();
        server.createContext("/api/chat", exchange -> {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            String inputText = request.path("messages").get(1).path("content").asText();
            assertTrue(inputText.length() <= 6_000);
            requests.incrementAndGet();
            sendJson(exchange, JSON.createObjectNode().set("message",
                            JSON.createObjectNode().put("content", "{\"entities\":[],\"triples\":[]}")));
        });
        server.start();
        try {
            KnowledgeGraphPopulator populator = new KnowledgeGraphPopulator(
                            new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort()), "test-model");
            assertEquals(0, populator.populate(new QuadStore(), "fact ".repeat(1_300), "long-document"));
            assertTrue(requests.get() > 1);
        } finally {
            server.stop(0);
        }
    }

    private static void sendJson(com.sun.net.httpserver.HttpExchange exchange, JsonNode value) throws IOException {
        byte[] body = JSON.writeValueAsString(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (var output = exchange.getResponseBody()) {
            output.write(body);
        }
    }
}
