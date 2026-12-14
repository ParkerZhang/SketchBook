package com.interview.java21.basic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CollectionsTest {
    @Test
    void arrayListAddGetRemove() {
        List<String> list = new ArrayList<>();
        list.add("a");
        list.add("b");
        assertEquals("b", list.get(1));
        list.remove("a");
        assertEquals(1, list.size());
    }

    @Test
    void linkedListAddGetRemove() {
        List<String> list = new LinkedList<>();
        list.add("a");
        list.add("b");
        assertEquals("b", list.get(1));
        list.remove("a");
        assertEquals(1, list.size());
    }

    @Test
    void hashMapPutGetContainsKey() {
        Map<String, Integer> map = new HashMap<>();
        map.put("a", 1);
        map.put("b", 2);
        assertEquals(Integer.valueOf(1), map.get("a"));
        assertTrue(map.containsKey("b"));
    }
}
