package com.interview.java21.basic;

public final class StringExercises {
    private StringExercises() {
    }

    public static String reverse(String s) {
        return new StringBuilder(s).reverse().toString();
    }

    public static int countChars(String s) {
        return s == null ? 0 : s.length();
    }
}
