package com.interview.etl.reconcile;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconcilerTest {

    @Test
    void detectsMissingAndMismatch() {
        Map<String, BigDecimal> source = Map.of(
                "A", new BigDecimal("100"),
                "B", new BigDecimal("50"),
                "C", new BigDecimal("10"));
        Map<String, BigDecimal> target = Map.of(
                "A", new BigDecimal("100"),
                "B", new BigDecimal("60"),
                "D", new BigDecimal("5"));

        ReconResult result = Reconciler.reconcile(source, target);

        assertFalse(result.balanced());
        assertEquals(List.of("C"), result.missingInTarget());
        assertEquals(List.of("D"), result.missingInSource());
        assertEquals(new BigDecimal("-10"), result.amountMismatches().get("B"));
    }

    @Test
    void balancedWhenEqual() {
        Map<String, BigDecimal> values = Map.of("A", new BigDecimal("1"));
        assertTrue(Reconciler.reconcile(values, values).balanced());
    }
}
