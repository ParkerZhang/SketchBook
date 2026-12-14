package com.interview.etl.pipeline;

import com.interview.etl.csv.CsvParser;
import com.interview.etl.model.Row;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 流式 CSV 读取器：逐行读取，适合大文件，避免一次性载入内存。
 */
public final class CsvRecordReader implements RecordReader {

    private final BufferedReader reader;
    private final List<String> header;
    private Row nextRow;

    public CsvRecordReader(Path path) throws IOException {
        this.reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
        String headerLine = reader.readLine();
        if (headerLine == null) {
            this.header = List.of();
        } else {
            this.header = CsvParser.parseLine(stripBom(headerLine));
        }
        advance();
    }

    private void advance() throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            List<String> values = CsvParser.parseLine(line);
            Map<String, String> map = new LinkedHashMap<>();
            for (int i = 0; i < header.size(); i++) {
                map.put(header.get(i), i < values.size() ? values.get(i) : "");
            }
            nextRow = new Row(map);
            return;
        }
        nextRow = null;
    }

    @Override
    public boolean hasNext() {
        return nextRow != null;
    }

    @Override
    public Row next() {
        Row current = nextRow;
        try {
            advance();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return current;
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }

    private static String stripBom(String s) {
        return (!s.isEmpty() && s.charAt(0) == '\uFEFF') ? s.substring(1) : s;
    }
}
