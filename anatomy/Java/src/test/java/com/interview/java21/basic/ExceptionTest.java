package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionTest {
    @Test
    void throwsWhenAgeIsInvalid() {
        assertThrows(InvalidAgeException.class, () -> AgeValidator.validate(-1));
    }

    @Test
    void returnsValidAge() {
        assertEquals(10, AgeValidator.validate(10));
    }
}
