package com.example.myapp;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
@SpringBootTest
class RagIntegrationTest {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private ChatClient chatClient;

    @Test
    void testRagAnswer() {
        vectorStore.add(List.of(
            new Document("Anacletus and Birba are two cats living in the Whispering Woods.")
        ));

        var qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(SearchRequest.builder().topK(1).build())
            .build();

        var response = chatClient.prompt()
            .advisors(qaAdvisor)
            .user("Where do Anacletus and Birba live?")
            .call()
            .content();

        assertNotNull(response);
        System.out.println("RAG response: " + response);
        assertTrue(response.toLowerCase().contains("whispering"));
    }
}
