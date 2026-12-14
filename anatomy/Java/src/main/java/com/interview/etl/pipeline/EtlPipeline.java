package com.interview.etl.pipeline;

import com.interview.etl.model.Row;

import java.util.function.BiConsumer;

/**
 * 通用 ETL 管道：Reader -> Processor -> Writer。
 * 单条处理失败不会中断整个批次，而是计入 failed 并交给 errorHandler。
 */
public final class EtlPipeline {

    private final RecordReader reader;
    private final RecordProcessor processor;
    private final RecordWriter writer;
    private final BiConsumer<Row, Exception> errorHandler;

    public EtlPipeline(RecordReader reader, RecordProcessor processor, RecordWriter writer) {
        this(reader, processor, writer, (row, ex) -> {
        });
    }

    public EtlPipeline(RecordReader reader, RecordProcessor processor, RecordWriter writer,
                       BiConsumer<Row, Exception> errorHandler) {
        this.reader = reader;
        this.processor = processor;
        this.writer = writer;
        this.errorHandler = errorHandler;
    }

    public PipelineStats run() throws Exception {
        long read = 0;
        long processed = 0;
        long skipped = 0;
        long failed = 0;
        long written = 0;

        RecordReader r = reader;
        RecordWriter w = writer;
        try (r; w) {
            while (r.hasNext()) {
                Row source = r.next();
                read++;
                try {
                    Row target = processor.process(source);
                    if (target == null) {
                        skipped++;
                        continue;
                    }
                    w.write(target);
                    processed++;
                    written++;
                } catch (Exception e) {
                    failed++;
                    errorHandler.accept(source, e);
                }
            }
            w.flush();
        }
        return new PipelineStats(read, processed, skipped, failed, written);
    }
}
