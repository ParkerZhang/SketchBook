package com.interview.java21.java21;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SwitchExpressionsTest {

    @Test
    void detectsWorkdayFromEnum() {
        assertTrue(SwitchExpressions.isWorkday(Day.MONDAY));
        assertTrue(SwitchExpressions.isWorkday(Day.FRIDAY));
        assertFalse(SwitchExpressions.isWorkday(Day.SATURDAY));
        assertFalse(SwitchExpressions.isWorkday(Day.SUNDAY));
    }

    @Test
    void mapsStatusCodesToCategories() {
        assertEquals("success", SwitchExpressions.describe(200));
        assertEquals("success", SwitchExpressions.describe(201));
        assertEquals("client error", SwitchExpressions.describe(404));
        assertEquals("server error", SwitchExpressions.describe(503));
        assertEquals("unknown", SwitchExpressions.describe(599));
    }
}
