package com.interview.etl.pipeline;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DeduplicatingProcessorTest {

    @Test
    void dropsDuplicateKeys() throws Exception {
        DeduplicatingProcessor processor =
                new DeduplicatingProcessor(row -> row, row -> row.getOrEmpty("id"));

        assertNotNull(processor.process(Row.of("id", "1")));
        assertNull(processor.process(Row.of("id", "1")));
        assertNotNull(processor.process(Row.of("id", "2")));
    }
}
