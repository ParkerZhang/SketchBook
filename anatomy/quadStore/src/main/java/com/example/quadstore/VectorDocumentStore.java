package com.example.quadstore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

final class VectorDocumentStore {
    record Document(String id, String text) {
        Document {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(text, "text");
        }
    }

    record Match(Document document, double score) {
    }

    private final OllamaClient ollama;
    private final String embeddingModel;
    private final List<Document> documents;
    private final List<double[]> vectors;

    VectorDocumentStore(OllamaClient ollama, String embeddingModel, List<Document> documents)
            throws IOException {
        this.ollama = Objects.requireNonNull(ollama, "ollama");
        this.embeddingModel = Objects.requireNonNull(embeddingModel, "embeddingModel");
        this.documents = List.copyOf(documents);
        this.vectors = ollama.embed(embeddingModel,
                this.documents.stream().map(Document::text).toList());
        if (vectors.size() != this.documents.size()) {
            throw new IOException("Embedding count does not match document count");
        }
        validateDimensions(vectors);
    }

    List<Match> search(String query, int limit) throws IOException {
        Objects.requireNonNull(query, "query");
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        if (limit == 0 || documents.isEmpty() || query.isBlank()) {
            return List.of();
        }
        double[] queryVector = ollama.embed(embeddingModel, List.of(query)).get(0);
        if (queryVector.length != vectors.get(0).length) {
            throw new IOException("Query embedding dimensions do not match indexed documents");
        }
        List<Match> matches = new ArrayList<>(documents.size());
        for (int index = 0; index < documents.size(); index++) {
            matches.add(new Match(documents.get(index), cosineSimilarity(queryVector, vectors.get(index))));
        }
        matches.sort(Comparator.comparingDouble(Match::score).reversed());
        return List.copyOf(matches.subList(0, Math.min(limit, matches.size())));
    }

    private static void validateDimensions(List<double[]> vectors) throws IOException {
        if (vectors.isEmpty()) {
            return;
        }
        int dimensions = vectors.get(0).length;
        for (double[] vector : vectors) {
            if (vector.length != dimensions) {
                throw new IOException("Ollama returned embeddings with inconsistent dimensions");
            }
        }
    }

    private static double cosineSimilarity(double[] left, double[] right) throws IOException {
        if (left.length != right.length) {
            throw new IOException("Embedding dimensions do not match");
        }
        double dot = 0;
        double leftMagnitude = 0;
        double rightMagnitude = 0;
        for (int index = 0; index < left.length; index++) {
            dot += left[index] * right[index];
            leftMagnitude += left[index] * left[index];
            rightMagnitude += right[index] * right[index];
        }
        if (leftMagnitude == 0 || rightMagnitude == 0) {
            return 0;
        }
        return dot / (Math.sqrt(leftMagnitude) * Math.sqrt(rightMagnitude));
    }
}
