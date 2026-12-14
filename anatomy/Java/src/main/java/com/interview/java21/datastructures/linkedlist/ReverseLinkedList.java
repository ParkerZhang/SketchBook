package com.interview.java21.datastructures.linkedlist;

public final class ReverseLinkedList {

    public static final class ListNode<T> {
        private final T value;
        private ListNode<T> next;

        public ListNode(T value) {
            this.value = value;
        }

        public static <T> ListNode<T> of(T value, ListNode<T> next) {
            ListNode<T> node = new ListNode<>(value);
            node.next = next;
            return node;
        }

        public T getValue() {
            return value;
        }

        public ListNode<T> getNext() {
            return next;
        }

        void setNext(ListNode<T> next) {
            this.next = next;
        }
    }

    private ReverseLinkedList() {
    }

    public static <T> ListNode<T> reverse(ListNode<T> head) {
        ListNode<T> previous = null;
        ListNode<T> current = head;
        while (current != null) {
            ListNode<T> next = current.getNext();
            current.setNext(previous);
            previous = current;
            current = next;
        }
        return previous;
    }

    public static <T> ListNode<T> reverseRecursive(ListNode<T> head) {
        if (head == null || head.getNext() == null) {
            return head;
        }
        ListNode<T> newHead = reverseRecursive(head.getNext());
        head.getNext().setNext(head);
        head.setNext(null);
        return newHead;
    }
}
