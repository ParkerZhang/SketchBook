package com.example.quadstore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OllamaClient {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(2);

    private final URI baseUri;
    private final HttpClient httpClient;

    public OllamaClient(String baseUrl) {
        Objects.requireNonNull(baseUrl, "baseUrl");
        String normalized = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.baseUri = URI.create(normalized);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public List<double[]> embed(String model, List<String> inputs) throws IOException {
        Objects.requireNonNull(inputs, "inputs");
        if (inputs.isEmpty()) {
            return List.of();
        }
        ObjectNode requestBody = JSON.createObjectNode();
        requestBody.put("model", model);
        ArrayNode input = requestBody.putArray("input");
        inputs.forEach(input::add);
        JsonNode response = post("api/embed", requestBody);
        JsonNode embeddings = response.path("embeddings");
        if (!embeddings.isArray() || embeddings.size() != inputs.size()) {
            throw new IOException("Ollama returned an unexpected embeddings response");
        }
        List<double[]> vectors = new ArrayList<>(embeddings.size());
        for (JsonNode embedding : embeddings) {
            if (!embedding.isArray() || embedding.isEmpty()) {
                throw new IOException("Ollama returned an empty or invalid embedding");
            }
            double[] vector = new double[embedding.size()];
            for (int index = 0; index < vector.length; index++) {
                JsonNode value = embedding.get(index);
                if (!value.isNumber() || !Double.isFinite(value.doubleValue())) {
                    throw new IOException("Ollama returned a non-numeric embedding value");
                }
                vector[index] = value.doubleValue();
            }
            vectors.add(vector);
        }
        return List.copyOf(vectors);
    }

    public String chat(String model, String systemPrompt, String userPrompt) throws IOException {
        return chat(model, systemPrompt, userPrompt, false);
    }

    public String chatJson(String model, String systemPrompt, String userPrompt) throws IOException {
        return chat(model, systemPrompt, userPrompt, true);
    }

    private String chat(String model, String systemPrompt, String userPrompt, boolean jsonFormat)
            throws IOException {
        ObjectNode requestBody = JSON.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("stream", false);
        if (jsonFormat) {
            requestBody.put("format", "json");
        }
        ArrayNode messages = requestBody.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);

        JsonNode response = post("api/chat", requestBody);
        JsonNode content = response.path("message").path("content");
        if (!content.isTextual()) {
            throw new IOException("Ollama returned a chat response without message content");
        }
        return content.asText();
    }

    private JsonNode post(String endpoint, JsonNode body) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve(endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                .build();
        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while calling Ollama at " + request.uri(), exception);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Ollama request failed with HTTP " + response.statusCode()
                    + " from " + request.uri() + ": " + response.body());
        }
        try {
            return JSON.readTree(response.body());
        } catch (IOException exception) {
            throw new IOException("Ollama returned invalid JSON from " + request.uri(), exception);
        }
    }
}
