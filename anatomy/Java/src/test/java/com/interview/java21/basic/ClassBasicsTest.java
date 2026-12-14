package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClassBasicsTest {
    @Test
    void personStoresNameAndAge() {
        Person person = new Person("Ada", 36);
        assertEquals("Ada", person.getName());
        assertEquals(36, person.getAge());
        person.setAge(37);
        assertEquals(37, person.getAge());
    }
}
