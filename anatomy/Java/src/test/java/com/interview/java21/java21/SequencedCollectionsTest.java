package com.interview.java21.java21;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SequencedCollectionsTest {

    @Test
    void describesFirstLastAndReversed() {
        List<String> list = List.of("a", "b", "c");
        assertEquals("first=a last=c reversed=[c, b, a]", SequencedCollections.describe(list));
    }
}
