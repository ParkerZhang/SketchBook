package com.interview.java21.java21;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SealedInterfacesDemoTest {

    @Test
    void computesAreaOfCircle() {
        assertEquals(Math.PI * 4, SealedInterfacesDemo.area(new Circle(2)), 1e-9);
    }

    @Test
    void computesAreaOfRectangle() {
        assertEquals(12.0, SealedInterfacesDemo.area(new Rectangle(3, 4)), 1e-9);
    }
}
