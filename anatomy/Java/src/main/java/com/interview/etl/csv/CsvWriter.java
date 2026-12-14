package com.interview.etl.csv;

import com.interview.etl.model.Row;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * CSV 写出工具：按固定表头顺序输出，自动转义特殊字符。
 */
public final class CsvWriter implements Closeable {

    private final BufferedWriter writer;
    private final List<String> header;

    public CsvWriter(Path path, List<String> header) throws IOException {
        this.header = List.copyOf(header);
        this.writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
        writer.write(CsvParser.toLine(this.header));
        writer.newLine();
    }

    public void writeRow(Row row) throws IOException {
        writeRow(row.asMap());
    }

    public void writeRow(Map<String, String> values) throws IOException {
        List<String> fields = header.stream()
                .map(h -> values.getOrDefault(h, ""))
                .toList();
        writer.write(CsvParser.toLine(fields));
        writer.newLine();
    }

    public void flush() throws IOException {
        writer.flush();
    }

    @Override
    public void close() throws IOException {
        writer.close();
    }
}
