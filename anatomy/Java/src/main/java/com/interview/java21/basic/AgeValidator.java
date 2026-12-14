package com.interview.java21.basic;

public final class AgeValidator {
    private AgeValidator() {
    }

    public static int validate(int age) {
        if (age < 0) {
            throw new InvalidAgeException("Age cannot be negative");
        }
        return age;
    }
}
