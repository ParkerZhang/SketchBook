package com.interview.etl.pipeline;

import com.interview.etl.model.Row;

import java.util.ArrayList;
import java.util.List;

/**
 * 把写出结果收集到内存的 Writer，便于测试与演示。
 */
public final class CollectingWriter implements RecordWriter {

    private final List<Row> rows = new ArrayList<>();

    @Override
    public void write(Row row) {
        rows.add(row);
    }

    public List<Row> rows() {
        return List.copyOf(rows);
    }
}
