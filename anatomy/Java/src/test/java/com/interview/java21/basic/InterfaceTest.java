package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InterfaceTest {
    @Test
    void birdImplementsFlyable() {
        Flyable bird = new Bird();
        assertEquals("Chirp", bird.fly());
    }
}
