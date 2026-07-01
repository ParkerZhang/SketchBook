package com.example.myapp.store;

import java.util.List;
import java.util.Map;

import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.myapp.csv.EmployeeStore;
import com.example.myapp.csv.PersonStore;
import com.example.myapp.csv.ProfileService;

@RestController
@RequestMapping("/api")
public class ReviewStore {

    private final VectorStore vectorStore;
    private final EmployeeStore employeeStore;
    private final PersonStore personStore;
    private final ProfileService profileService;

    public ReviewStore(VectorStore vectorStore, EmployeeStore employeeStore, PersonStore personStore, ProfileService profileService) {
        this.vectorStore = vectorStore;
        this.employeeStore = employeeStore;
        this.personStore = personStore;
        this.profileService = profileService;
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

    @GetMapping("/memory-stores")
    Map<String, Object> listMemoryStores() {
        return Map.of(
            "employees", employeeStore.findAllEmployees(),
            "people", personStore.findAllPeople(),
            "profiles", profileService.findAll()
        );
    }
}
