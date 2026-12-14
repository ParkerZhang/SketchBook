package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FizzBuzzTest {
    @Test
    void returnsFizzBuzzForMultipleOf15() {
        assertEquals("FizzBuzz", FizzBuzz.fizzBuzz(15));
    }

    @Test
    void returnsNumberFor7() {
        assertEquals("7", FizzBuzz.fizzBuzz(7));
    }
}
