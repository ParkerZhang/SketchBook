package com.interview.etl.csv;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvWriterTest {

    @Test
    void writesHeaderAndRows(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("out.csv");
        try (CsvWriter writer = new CsvWriter(file, java.util.List.of("id", "name"))) {
            writer.writeRow(Row.of("id", "1", "name", "a,b"));
        }
        assertEquals("id,name\n1,\"a,b\"\n", Files.readString(file));
    }
}
