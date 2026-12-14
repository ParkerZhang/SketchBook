package com.interview.etl.pipeline;

import com.interview.etl.model.Row;

/**
 * 抽取阶段：逐条读取源记录。
 */
public interface RecordReader extends AutoCloseable {

    boolean hasNext() throws Exception;

    Row next() throws Exception;

    @Override
    default void close() throws Exception {
    }
}
