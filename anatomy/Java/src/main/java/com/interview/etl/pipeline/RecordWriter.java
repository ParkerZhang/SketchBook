package com.interview.etl.pipeline;

import com.interview.etl.model.Row;

/**
 * 加载阶段：写出单条目标记录。
 */
public interface RecordWriter extends AutoCloseable {

    void write(Row row) throws Exception;

    default void flush() throws Exception {
    }

    @Override
    default void close() throws Exception {
    }
}
