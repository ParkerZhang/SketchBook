package com.interview.etl.mapping;

import com.interview.etl.model.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 字段映射工厂：用简洁的 DSL 构造常见映射规则。
 */
public final class Mappings {

    private Mappings() {
    }

    public static FieldMapping direct(String target, String source) {
        return new FieldMapping(target, MappingType.DIRECT, List.of(source),
                row -> row.getOrEmpty(source));
    }

    public static FieldMapping constant(String target, String value) {
        return new FieldMapping(target, MappingType.CONSTANT, List.of(), row -> value);
    }

    public static FieldMapping concat(String target, String separator, String... sources) {
        List<String> src = List.of(sources);
        return new FieldMapping(target, MappingType.CONCAT, src, row -> {
            List<String> parts = new ArrayList<>();
            for (String s : src) {
                String v = row.getOrEmpty(s).trim();
                if (!v.isEmpty()) {
                    parts.add(v);
                }
            }
            return String.join(separator, parts);
        });
    }

    public static FieldMapping lookup(String target, String source,
                                      Map<String, String> table, String defaultValue) {
        return new FieldMapping(target, MappingType.LOOKUP, List.of(source),
                row -> table.getOrDefault(row.getOrEmpty(source).trim(), defaultValue));
    }

    public static FieldMapping derived(String target, List<String> sources,
                                       Function<Row, String> fn) {
        return new FieldMapping(target, MappingType.DERIVED, sources, fn);
    }

    public static FieldMapping conditional(String target, String source,
                                           Predicate<String> condition,
                                           String whenTrue, String whenFalse) {
        return new FieldMapping(target, MappingType.CONDITIONAL, List.of(source),
                row -> condition.test(row.getOrEmpty(source)) ? whenTrue : whenFalse);
    }

    public static FieldMapping upper(String target, String source) {
        return derived(target, List.of(source),
                row -> row.getOrEmpty(source).trim().toUpperCase());
    }
}
