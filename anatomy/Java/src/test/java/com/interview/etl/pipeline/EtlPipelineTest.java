package com.interview.etl.pipeline;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EtlPipelineTest {

    @Test
    void processesSkipsAndCountsFailures() throws Exception {
        List<Row> input = List.of(
                Row.of("id", "1"),
                Row.of("id", "2"),
                Row.of("id", "3"));

        RecordProcessor processor = row -> {
            String id = row.getOrEmpty("id");
            if (id.equals("3")) {
                throw new IllegalStateException("bad");
            }
            return row.with("processed", "yes");
        };

        CollectingWriter writer = new CollectingWriter();
        List<String> errors = new ArrayList<>();
        EtlPipeline pipeline = new EtlPipeline(new ListReader(input), processor, writer,
                (row, ex) -> errors.add(row.getOrEmpty("id")));

        PipelineStats stats = pipeline.run();

        assertEquals(3, stats.read());
        assertEquals(2, stats.processed());
        assertEquals(0, stats.skipped());
        assertEquals(1, stats.failed());
        assertEquals(2, stats.written());
        assertEquals(List.of("3"), errors);
    }

    @Test
    void skippedWhenProcessorReturnsNull() throws Exception {
        List<Row> input = List.of(Row.of("id", "1"), Row.of("id", "2"));
        RecordProcessor processor = row -> row.getOrEmpty("id").equals("2") ? null : row;

        PipelineStats stats = new EtlPipeline(new ListReader(input), processor, new CollectingWriter()).run();

        assertEquals(1, stats.skipped());
        assertEquals(1, stats.written());
    }

    private static final class ListReader implements RecordReader {
        private final Iterator<Row> iterator;

        ListReader(List<Row> rows) {
            this.iterator = rows.iterator();
        }

        @Override
        public boolean hasNext() {
            return iterator.hasNext();
        }

        @Override
        public Row next() {
            return iterator.next();
        }
    }
}
