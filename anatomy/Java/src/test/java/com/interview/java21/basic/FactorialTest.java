package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FactorialTest {
    @Test
    void recursiveFactorial() {
        assertEquals(120, Factorial.factorial(5));
    }

    @Test
    void iterativeFactorial() {
        assertEquals(120, Factorial.factorialIterative(5));
    }
}
