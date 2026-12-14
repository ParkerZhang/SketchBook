package com.interview.etl.mapping;

import com.interview.etl.model.Row;

import java.util.List;
import java.util.function.Function;

/**
 * 一条字段映射：描述「目标字段」由「哪些源字段」经过「什么转换」得到。
 * transformer 负责实际取值，sourceFields / type 用于文档与数据血缘。
 */
public record FieldMapping(
        String targetField,
        MappingType type,
        List<String> sourceFields,
        Function<Row, String> transformer) {

    public FieldMapping {
        sourceFields = List.copyOf(sourceFields);
    }

    public String apply(Row row) {
        return transformer.apply(row);
    }
}
