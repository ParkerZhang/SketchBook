package com.interview.java21.design;

import java.util.LinkedHashMap;
import java.util.Map;

public final class LRUCache<K, V> {

    private final int capacity;
    private final Map<K, V> cache = new LinkedHashMap<K, V>(16, 0.75f, true);

    public LRUCache(int capacity) {
        this.capacity = capacity;
    }

    public V get(K key) {
        V value = cache.get(key);
        return value;
    }

    public V put(K key, V value) {
        V previous = cache.put(key, value);
        if (cache.size() > capacity) {
            K eldestKey = cache.keySet().iterator().next();
            previous = cache.remove(eldestKey);
        }
        return previous;
    }

    public V remove(K key) {
        return cache.remove(key);
    }

    public int size() {
        return cache.size();
    }
}
