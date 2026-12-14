package com.interview.java21.concurrency;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThreadSafeSingletonTest {

    @Test
    void returnsSameInstanceOnEveryCall() {
        ThreadSafeSingleton first = ThreadSafeSingleton.getInstance();
        ThreadSafeSingleton second = ThreadSafeSingleton.getInstance();
        assertNotNull(first);
        assertSame(first, second);
    }
}
