package com.interview.java21.concurrency;

import java.util.concurrent.atomic.AtomicInteger;

public final class VirtualThreadsDemo {

    private VirtualThreadsDemo() {
    }

    public static boolean runTask(Runnable task) throws InterruptedException {
        Thread virtualThread = Thread.startVirtualThread(task);
        virtualThread.join();
        return true;
    }

    public static int countExecutions(int taskCount) throws InterruptedException {
        AtomicInteger executed = new AtomicInteger();
        Thread[] threads = new Thread[taskCount];
        for (int i = 0; i < taskCount; i++) {
            threads[i] = Thread.startVirtualThread(() -> executed.incrementAndGet());
        }
        for (Thread thread : threads) {
            thread.join();
        }
        return executed.get();
    }
}
