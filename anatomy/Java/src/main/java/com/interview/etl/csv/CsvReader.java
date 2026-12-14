package com.interview.etl.csv;

import com.interview.etl.model.Row;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * CSV 读取工具：首行为表头，逐行回调，适合中小文件或演示。
 * 大文件请使用流式读取（见 {@code CsvRecordReader}）。
 */
public final class CsvReader {

    private CsvReader() {
    }

    public static List<Row> readAll(Path path) throws IOException {
        List<Row> rows = new ArrayList<>();
        forEach(path, rows::add);
        return rows;
    }

    public static void forEach(Path path, Consumer<Row> consumer) throws IOException {
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return;
            }
            List<String> header = CsvParser.parseLine(stripBom(headerLine));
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
                consumer.accept(new Row(map));
            }
        }
    }

    private static String stripBom(String s) {
        return (!s.isEmpty() && s.charAt(0) == '\uFEFF') ? s.substring(1) : s;
    }
}
