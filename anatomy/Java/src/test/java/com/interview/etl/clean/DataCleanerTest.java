package com.interview.etl.clean;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DataCleanerTest {

    @Test
    void trimsAllFields() {
        Row row = DataCleaner.trimAll(Row.of("a", " x ", "b", " y "));
        assertEquals("x", row.get("a"));
        assertEquals("y", row.get("b"));
    }

    @Test
    void dedupesByKey() {
        List<Row> rows = List.of(
                Row.of("id", "1"),
                Row.of("id", "1"),
                Row.of("id", "2"));
        assertEquals(2, DataCleaner.dedupe(rows, r -> r.getOrEmpty("id")).size());
    }

    @Test
    void parsesAmountWithCommaAndSymbol() {
        assertEquals(new BigDecimal("1250.50"), DataCleaner.parseAmount(" $1,250.50 "));
    }

    @Test
    void normalizesDate() {
        assertEquals("2026/01/05",
                DataCleaner.normalizeDate("2026-01-05", "yyyy-MM-dd", "yyyy/MM/dd"));
    }

    @Test
    void removesBlankRows() {
        List<Row> rows = List.of(Row.of("a", ""), Row.of("a", "x"));
        assertEquals(1, DataCleaner.removeBlankRows(rows).size());
    }
}
