package com.interview.etl;

@FunctionalInterface
public interface Transformer<I, O> {

    O transform(I input) throws Exception;
}
