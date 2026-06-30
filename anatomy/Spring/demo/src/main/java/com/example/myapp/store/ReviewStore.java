package com.example.myapp.store;

import java.util.List;
import java.util.Map;

import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ReviewStore {

    private final VectorStore vectorStore;

    public ReviewStore(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @GetMapping("/documents")
    List<Map<String, Object>> listDocuments() {
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query("")
                .topK(10000)
                .similarityThreshold(SearchRequest.SIMILARITY_THRESHOLD_ACCEPT_ALL)
                .build())
            .stream()
            .map(doc -> Map.<String, Object>of(
                "id", doc.getId(),
                "text", doc.getText(),
                "score", doc.getScore()
            ))
            .toList();
    }
}
