package com.interview.java21.basic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InheritancePolymorphismTest {
    @Test
    void dogOverridesSound() {
        Animal animal = new Dog("Rex");
        assertEquals("Woof", animal.sound());
    }
}
