package com.interview.etl.mapping;

import com.interview.etl.model.Row;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 映射引擎：按映射规格把一条源记录转换为一条目标记录。
 */
public final class MappingEngine {

    private final MappingSpec spec;

    public MappingEngine(MappingSpec spec) {
        this.spec = spec;
    }

    public Row map(Row source) {
        Map<String, String> target = new LinkedHashMap<>();
        for (FieldMapping mapping : spec.mappings()) {
            target.put(mapping.targetField(), mapping.apply(source));
        }
        return new Row(target);
    }

    public MappingSpec spec() {
        return spec;
    }
}
