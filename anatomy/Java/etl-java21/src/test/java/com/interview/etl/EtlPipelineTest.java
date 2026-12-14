package com.interview.etl;

import com.interview.etl.demo.ListExtractor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EtlPipelineTest {

    @Test
    void loadsFullBatchesAndFinalPartialBatch() throws Exception {
        List<List<String>> loadedBatches = new ArrayList<>();
        Loader<String> loader = new Loader<>() {
            @Override
            public void load(String item) {
                throw new AssertionError("Expected batch loading");
            }

            @Override
            public void loadBatch(List<String> batch) {
                loadedBatches.add(batch);
            }
        };
        var pipeline = new EtlPipeline<>(
                new ListExtractor<>(List.of("one", "two", "three", "four", "five")),
                String::toUpperCase,
                loader,
                2);

        pipeline.run();

        assertEquals(List.of(
                List.of("ONE", "TWO"),
                List.of("THREE", "FOUR"),
                List.of("FIVE")), loadedBatches);
    }

    @Test
    void rejectsNonPositiveBatchSize() {
        assertThrows(IllegalArgumentException.class, () -> new EtlPipeline<>(
                new ListExtractor<>(List.of()),
                String::toUpperCase,
                new com.interview.etl.demo.ConsoleLoader(),
                0));
    }
}
