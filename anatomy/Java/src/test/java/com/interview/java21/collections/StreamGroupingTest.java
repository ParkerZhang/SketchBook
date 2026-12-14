package com.interview.java21.collections;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class StreamGroupingTest {

    @Test
    void countByGroupsItemsByClassifier() {
        Map<String, Long> counts = StreamGrouping.countBy(
                List.of("apple", "banana", "apple", "cherry"),
                Function.identity());

        assertEquals(2L, counts.get("apple"));
        assertEquals(1L, counts.get("banana"));
        assertEquals(1L, counts.get("cherry"));
    }
}
