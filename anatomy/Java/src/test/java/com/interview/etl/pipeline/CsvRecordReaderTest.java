package com.interview.etl.pipeline;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvRecordReaderTest {

    @Test
    void streamsRowsWithHeader(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("t.csv");
        Files.writeString(file, "id,name\n1,Tom\n2,Jerry\n");

        List<Row> rows = new ArrayList<>();
        try (CsvRecordReader reader = new CsvRecordReader(file)) {
            while (reader.hasNext()) {
                rows.add(reader.next());
            }
        }

        assertEquals(2, rows.size());
        assertEquals("Tom", rows.get(0).get("name"));
        assertEquals("2", rows.get(1).get("id"));
    }

    @Test
    void skipsBlankLines(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("t.csv");
        Files.writeString(file, "id\n1\n\n2\n");

        List<Row> rows = new ArrayList<>();
        try (CsvRecordReader reader = new CsvRecordReader(file)) {
            while (reader.hasNext()) {
                rows.add(reader.next());
            }
        }
        assertEquals(2, rows.size());
    }
}
