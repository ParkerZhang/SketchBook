package com.interview.java21.datastructures.hashmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TwoSumTest {

    @Test
    void returnsCorrectIndicesForSimplePair() {
        assertArrayEquals(new int[]{0, 1}, TwoSum.twoSum(new int[]{2, 7, 11, 15}, 9));
    }

    @Test
    void returnsCorrectIndicesRegardlessOfOrder() {
        assertArrayEquals(new int[]{1, 2}, TwoSum.twoSum(new int[]{3, 2, 4}, 6));
    }

    @Test
    void returnsNullWhenNoPairExists() {
        assertNull(TwoSum.twoSum(new int[]{1, 2, 3}, 7));
    }
}
