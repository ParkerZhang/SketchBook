package com.example.myapp.ingest;

import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TextIngestion {

    private final VectorStore vectorStore;

    public TextIngestion(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostMapping("/documents")
    Map<String, String> ingest(@RequestBody Map<String, String> body) {
        vectorStore.add(List.of(new Document(body.get("content"))));
        return Map.of("status", "ingested");
    }
}
