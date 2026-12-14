package com.interview.java21.java21;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextBlocksTest {

    @Test
    void greetingIncludesNameAndWelcome() {
        String greeting = TextBlocks.greeting("World");
        assertTrue(greeting.contains("Hello, World!"));
        assertTrue(greeting.contains("Welcome to Java 21."));
    }
}
