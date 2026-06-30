package com.example.myapp.query;

import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AskQuestion {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    public AskQuestion(VectorStore vectorStore, ChatClient chatClient) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClient;
    }

    @PostMapping("/ask")
    Map<String, String> ask(@RequestBody Map<String, String> body) {
        var qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(SearchRequest.builder().topK(1).build())
            .build();

        var answer = chatClient.prompt()
            .advisors(qaAdvisor)
            .user(body.get("question"))
            .call()
            .content();

        return Map.of("answer", answer);
    }
}
