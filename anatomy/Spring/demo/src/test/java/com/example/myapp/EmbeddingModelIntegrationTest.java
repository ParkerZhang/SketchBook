package com.example.myapp;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class EmbeddingModelIntegrationTest {

    @Autowired
    private EmbeddingModel embeddingModel;

    @Test
    void testEmbedding() {
        var response = embeddingModel.embedForResponse(List.of("Hello World"));
        assertNotNull(response);
        assertNotNull(response.getResult());
        assertTrue(response.getResult().getOutput().length > 0);
        System.out.println(Arrays.toString(response.getResult().getOutput()));
    }
}
