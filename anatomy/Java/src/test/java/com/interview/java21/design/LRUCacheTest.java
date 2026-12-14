package com.interview.java21.design;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LRUCacheTest {

    @Test
    void getReturnsNullForMissingKey() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        assertNull(cache.get(99));
    }

    @Test
    void putEvictsLeastRecentlyUsedEntry() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        cache.put(1, 1);
        cache.put(2, 2);
        assertEquals(1, cache.get(1));
        cache.put(3, 3);
        assertNull(cache.get(2));
        assertEquals(3, cache.get(3));

        cache.put(4, 4);
        assertNull(cache.get(1));
        assertEquals(4, cache.get(4));
    }

    @Test
    void putReturnsPreviousValueForExistingKey() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        cache.put(1, 10);
        assertEquals(10, cache.put(1, 20));
        assertEquals(20, cache.get(1));
        assertEquals(1, cache.size());
    }
}
