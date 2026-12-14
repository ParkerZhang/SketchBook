package com.interview.etl.pipeline;

import com.interview.etl.model.Row;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/**
 * 去重处理器的装饰器：按业务主键去重，重复记录返回 null（被计为 skipped）。
 */
public final class DeduplicatingProcessor implements RecordProcessor {

    private final RecordProcessor delegate;
    private final Function<Row, String> keyFn;
    private final Set<String> seen = new HashSet<>();

    public DeduplicatingProcessor(RecordProcessor delegate, Function<Row, String> keyFn) {
        this.delegate = delegate;
        this.keyFn = keyFn;
    }

    @Override
    public Row process(Row row) throws Exception {
        if (!seen.add(keyFn.apply(row))) {
            return null;
        }
        return delegate.process(row);
    }
}
