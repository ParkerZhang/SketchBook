package com.interview.java21.concurrency;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class VirtualThreadsDemoTest {

    @Test
    void runTaskExecutesAndReportsSuccess() throws InterruptedException {
        AtomicInteger executed = new AtomicInteger();
        Runnable task = executed::incrementAndGet;
        assertTrue(VirtualThreadsDemo.runTask(task));
        assertEquals(1, executed.get());
    }

    @Test
    void countExecutionsCountsThreadsThatRan() throws InterruptedException {
        assertEquals(5, VirtualThreadsDemo.countExecutions(5));
    }
}
