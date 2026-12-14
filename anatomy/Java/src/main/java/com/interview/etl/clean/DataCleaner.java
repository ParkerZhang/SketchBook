package com.interview.etl.clean;

import com.interview.etl.model.Row;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * 数据清洗工具：去空格、去空行、去重、日期标准化、金额解析。
 */
public final class DataCleaner {

    private DataCleaner() {
    }

    public static Row trimAll(Row row) {
        Map<String, String> trimmed = new LinkedHashMap<>();
        row.asMap().forEach((k, v) -> trimmed.put(k, v == null ? "" : v.trim()));
        return new Row(trimmed);
    }

    public static List<Row> removeBlankRows(List<Row> rows) {
        List<Row> result = new ArrayList<>();
        for (Row row : rows) {
            boolean blank = row.asMap().values().stream()
                    .allMatch(v -> v == null || v.isBlank());
            if (!blank) {
                result.add(row);
            }
        }
        return result;
    }

    public static List<Row> dedupe(List<Row> rows, Function<Row, String> keyFn) {
        Set<String> seen = new LinkedHashSet<>();
        List<Row> result = new ArrayList<>();
        for (Row row : rows) {
            if (seen.add(keyFn.apply(row))) {
                result.add(row);
            }
        }
        return result;
    }

    public static String normalizeDate(String raw, String inputPattern, String outputPattern) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        DateTimeFormatter in = DateTimeFormatter.ofPattern(inputPattern.trim());
        DateTimeFormatter out = DateTimeFormatter.ofPattern(outputPattern.trim());
        return LocalDate.parse(raw.trim(), in).format(out);
    }

    public static BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        String cleaned = raw.trim()
                .replace(",", "")
                .replace("$", "")
                .replace("￥", "");
        return new BigDecimal(cleaned);
    }
}
