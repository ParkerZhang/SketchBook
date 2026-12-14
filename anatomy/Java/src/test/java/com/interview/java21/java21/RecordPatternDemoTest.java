package com.interview.java21.java21;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecordPatternDemoTest {

    @Test
    void detectsOriginUsingRecordPattern() {
        assertTrue(RecordPatternDemo.isOrigin(new Point(0, 0)));
        assertFalse(RecordPatternDemo.isOrigin(new Point(1, 1)));
    }

    @Test
    void extractsCoordinatesFromRecordPattern() {
        assertEquals(5, RecordPatternDemo.xCoordinate(new Point(5, 7)));
    }
}
