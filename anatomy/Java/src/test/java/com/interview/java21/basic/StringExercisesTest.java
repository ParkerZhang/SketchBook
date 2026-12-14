package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StringExercisesTest {
    @Test
    void reversesStringWithStringBuilder() {
        assertEquals("dlrow", StringExercises.reverse("world"));
    }

    @Test
    void countsChars() {
        assertEquals(5, StringExercises.countChars("hello"));
    }
}
