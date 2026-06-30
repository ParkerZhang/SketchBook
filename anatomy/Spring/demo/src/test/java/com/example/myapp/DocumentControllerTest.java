package com.example.myapp;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DocumentControllerTest {

    @LocalServerPort
    private int port;

    private RestClient client = RestClient.create();

    @Test
    void testIngestAndAsk() {
        var ingestResponse = client.post()
            .uri("http://localhost:" + port + "/api/documents")
            .body(Map.of("content", "Anacletus and Birba are two cats living in the Whispering Woods."))
            .retrieve()
            .body(String.class);
        assertNotNull(ingestResponse);
        assertTrue(ingestResponse.toLowerCase().contains("ingested"));

        var askResponse = client.post()
            .uri("http://localhost:" + port + "/api/ask")
            .body(Map.of("question", "Where do Anacletus and Birba live?"))
            .retrieve()
            .body(String.class);
        assertNotNull(askResponse);
        assertTrue(askResponse.toLowerCase().contains("whispering"));
    }

    @Test
    void testListDocuments() {
        client.post()
            .uri("http://localhost:" + port + "/api/documents")
            .body(Map.of("content", "Toronto is the capital of Ontario."))
            .retrieve()
            .toBodilessEntity();

        var docs = client.get()
            .uri("http://localhost:" + port + "/api/documents")
            .retrieve()
            .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});

        assertNotNull(docs);
        assertFalse(docs.isEmpty());
        assertTrue(docs.stream().anyMatch(
            d -> d.get("text").toString().contains("Toronto")));
    }
}
