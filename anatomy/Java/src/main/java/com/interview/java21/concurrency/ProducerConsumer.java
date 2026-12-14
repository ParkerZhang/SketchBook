package com.interview.java21.concurrency;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public final class ProducerConsumer {

    private ProducerConsumer() {
    }

    public static List<String> transfer(int itemCount, int bufferCapacity) throws InterruptedException {
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(bufferCapacity);
        List<String> consumed = new ArrayList<>(itemCount);

        Thread producer = new Thread(() -> {
            try {
                for (int i = 0; i < itemCount; i++) {
                    queue.put("item-" + i);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread consumer = new Thread(() -> {
            try {
                while (consumed.size() < itemCount) {
                    String item = queue.poll(5, java.util.concurrent.TimeUnit.SECONDS);
                    if (item != null) {
                        consumed.add(item);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
        return consumed;
    }
}
