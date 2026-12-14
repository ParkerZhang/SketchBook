package com.interview.java21.collections;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class StreamGrouping {

    private StreamGrouping() {
    }

    public static <T, K> Map<K, Long> countBy(List<T> items, Function<T, K> classifier) {
        return items.stream().collect(Collectors.groupingBy(classifier, Collectors.counting()));
    }
}
