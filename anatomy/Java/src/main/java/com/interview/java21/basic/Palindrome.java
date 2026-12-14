package com.interview.java21.basic;

public final class Palindrome {
    private Palindrome() {
    }

    public static boolean isPalindrome(String s) {
        String clean = s == null ? "" : s.toLowerCase().replaceAll("[^a-z0-9]", "");
        return clean.equals(new StringBuilder(clean).reverse().toString());
    }
}
