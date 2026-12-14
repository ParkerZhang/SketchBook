package com.interview.etl;

public interface Extractor<T> extends AutoCloseable {

    boolean hasNext() throws Exception;

    T extract() throws Exception;

    @Override
    default void close() throws Exception {
    }
}
