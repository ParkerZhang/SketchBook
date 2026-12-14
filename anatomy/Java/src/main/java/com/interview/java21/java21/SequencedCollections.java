package com.interview.java21.java21;

import java.util.List;

public final class SequencedCollections {

    private SequencedCollections() {
    }

    public static String describe(List<String> list) {
        return "first=%s last=%s reversed=%s"
                .formatted(list.getFirst(), list.getLast(), list.reversed());
    }
}
