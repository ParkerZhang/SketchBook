package com.interview.etl.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 通用数据行：以有序键值对表示一条源/目标记录。
 */
public final class Row {

    private final Map<String, String> values;

    public Row(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(values)));
    }

    public static Row of(String... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("必须以 key/value 成对出现");
        }
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return new Row(map);
    }

    public String get(String key) {
        return values.get(key);
    }

    public String getOrEmpty(String key) {
        return values.getOrDefault(key, "");
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    public Map<String, String> asMap() {
        return values;
    }

    public Set<String> fieldNames() {
        return values.keySet();
    }

    public Row with(String key, String value) {
        Map<String, String> copy = new LinkedHashMap<>(values);
        copy.put(key, value);
        return new Row(copy);
    }

    @Override
    public String toString() {
        return "Row" + values;
    }
}
