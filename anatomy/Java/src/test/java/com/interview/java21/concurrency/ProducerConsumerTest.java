package com.interview.java21.concurrency;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProducerConsumerTest {

    @Test
    void transferDeliversAllItemsInOrder() throws InterruptedException {
        List<String> consumed = ProducerConsumer.transfer(3, 2);
        assertEquals(List.of("item-0", "item-1", "item-2"), consumed);
    }

    @Test
    void transferWithCapacityOneDeliversAllItems() throws InterruptedException {
        List<String> consumed = ProducerConsumer.transfer(2, 1);
        assertEquals(List.of("item-0", "item-1"), consumed);
    }
}
