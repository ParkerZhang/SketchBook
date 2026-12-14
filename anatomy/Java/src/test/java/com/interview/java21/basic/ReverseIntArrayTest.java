package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReverseIntArrayTest {
    @Test
    void reversesArray() {
        assertArrayEquals(new int[]{5, 4, 3, 2,  1}, ReverseIntArray.reverse(new int[]{1, 2, 3, 4, 5}));
    }
}
