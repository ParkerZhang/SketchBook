package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CsvLoaderTest {

    @Test
    void throwsOnMissingResource() {
        assertThrows(IllegalArgumentException.class,
            () -> CsvLoader.load(Person.class, "/nonexistent.csv"));
    }

    @Test
    void convertString() {
        assertEquals("hello", CsvLoader.convert("hello", String.class));
    }

    @Test
    void convertInt() {
        assertEquals(42, CsvLoader.convert("42", int.class));
        assertEquals(42, CsvLoader.convert("42", Integer.class));
    }

    @Test
    void convertDouble() {
        assertEquals(3.14, (double) CsvLoader.convert("3.14", double.class), 0.001);
        assertEquals(3.14, (double) CsvLoader.convert("3.14", Double.class), 0.001);
    }

    @Test
    void convertBoolean() {
        assertEquals(true, CsvLoader.convert("true", boolean.class));
        assertEquals(false, CsvLoader.convert("false", boolean.class));
    }

    @Test
    void convertEmptyReturnsNull() {
        assertNull(CsvLoader.convert("", String.class));
        assertNull(CsvLoader.convert("", Integer.class));
    }

    @Test
    void convertUnsupportedTypeThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> CsvLoader.convert("x", Object.class));
    }

    @Test
    void emptyCsvReturnsEmptyList() {
        var records = CsvLoader.load(Person.class, "/com/example/myapp/csv/empty.csv");
        assertTrue(records.isEmpty());
    }

    @Test
    void fieldWithNoMatchingColumnIsNull() {
        var records = CsvLoader.load(Profile.class, "/com/example/myapp/csv/people.csv");
        assertNull(records.get(0).getCity());
    }
}
