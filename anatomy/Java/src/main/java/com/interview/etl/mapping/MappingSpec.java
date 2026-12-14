package com.interview.etl.mapping;

import java.util.List;

/**
 * 映射规格（mapping specification）：一组字段映射的集合。
 */
public record MappingSpec(List<FieldMapping> mappings) {

    public MappingSpec {
        mappings = List.copyOf(mappings);
    }
}
