package com.interview.java21.datastructures.linkedlist;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReverseLinkedListTest {

    private ReverseLinkedList.ListNode<String> listOf(String... values) {
        ReverseLinkedList.ListNode<String> head = null;
        ReverseLinkedList.ListNode<String> tail = null;
        for (String value : values) {
            ReverseLinkedList.ListNode<String> node = new ReverseLinkedList.ListNode<>(value);
            if (tail != null) {
                tail.setNext(node);
            }
            tail = node;
            if (head == null) {
                head = node;
            }
        }
        return head;
    }

    private List<String> valuesOf(ReverseLinkedList.ListNode<String> head) {
        List<String> values = new ArrayList<>();
        for (ReverseLinkedList.ListNode<String> node = head; node != null; node = node.getNext()) {
            values.add(node.getValue());
        }
        return values;
    }

    @Test
    void reverseBuildsDescendingOrder() {
        ReverseLinkedList.ListNode<String> head = listOf("1", "2", "3", "4", "5");
        ReverseLinkedList.ListNode<String> reversed = ReverseLinkedList.reverse(head);
        assertEquals(List.of("5", "4", "3", "2", "1"), valuesOf(reversed));
    }

    @Test
    void reverseOfNullReturnsNull() {
        assertNull(ReverseLinkedList.reverse(null));
    }

    @Test
    void reverseSingleNodeReturnsSameNode() {
        ReverseLinkedList.ListNode<String> head = listOf("42");
        assertEquals("42", ReverseLinkedList.reverse(head).getValue());
    }

    @Test
    void reverseRecursiveBuildsDescendingOrder() {
        ReverseLinkedList.ListNode<String> head = listOf("1", "2", "3");
        ReverseLinkedList.ListNode<String> reversed = ReverseLinkedList.reverseRecursive(head);
        assertEquals(List.of("3", "2", "1"), valuesOf(reversed));
    }
}
