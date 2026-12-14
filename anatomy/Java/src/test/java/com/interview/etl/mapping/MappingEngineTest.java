package com.interview.etl.mapping;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MappingEngineTest {

    @Test
    void appliesDirectConcatLookupDerivedAndConstant() {
        MappingSpec spec = new MappingSpec(List.of(
                Mappings.direct("id", "src_id"),
                Mappings.concat("fullName", " ", "first", "last"),
                Mappings.lookup("country", "cc", Map.of("US", "美国"), "未知"),
                Mappings.derived("total", List.of("qty", "price"),
                        row -> new BigDecimal(row.getOrEmpty("qty"))
                                .multiply(new BigDecimal(row.getOrEmpty("price")))
                                .toPlainString()),
                Mappings.constant("loaded", "true")));

        MappingEngine engine = new MappingEngine(spec);
        Row source = Row.of("src_id", "1", "first", "张", "last", "三",
                "cc", "US", "qty", "2", "price", "3.5");

        Row target = engine.map(source);

        assertEquals("1", target.get("id"));
        assertEquals("张 三", target.get("fullName"));
        assertEquals("美国", target.get("country"));
        assertEquals("7.0", target.get("total"));
        assertEquals("true", target.get("loaded"));
    }

    @Test
    void conditionalMapping() {
        FieldMapping mapping = Mappings.conditional("status", "code",
                "A"::equals, "Active", "Inactive");
        assertEquals("Active", mapping.apply(Row.of("code", "A")));
        assertEquals("Inactive", mapping.apply(Row.of("code", "B")));
    }
}
