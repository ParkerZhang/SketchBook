package com.interview.java21.java21;

public final class TextBlocks {

    private TextBlocks() {
    }

    public static String greeting(String name) {
        return """
            Hello, %s!
            Welcome to Java 21.
            """.formatted(name);
    }
}
