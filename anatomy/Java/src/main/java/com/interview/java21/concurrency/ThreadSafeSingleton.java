package com.interview.java21.concurrency;

public final class ThreadSafeSingleton {

    private ThreadSafeSingleton() {
    }

    private static final class Holder {
        private static final ThreadSafeSingleton INSTANCE = new ThreadSafeSingleton();
    }

    public static ThreadSafeSingleton getInstance() {
        return Holder.INSTANCE;
    }
}
