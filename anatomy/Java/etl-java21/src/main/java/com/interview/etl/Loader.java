package com.interview.etl;

import java.util.List;

public interface Loader<T> extends AutoCloseable {

    void load(T item) throws Exception;

    default void loadBatch(List<T> batch) throws Exception {
        for (T item : batch) {
            load(item);
        }
    }

    default void flush() throws Exception {
    }

    @Override
    default void close() throws Exception {
    }
}
