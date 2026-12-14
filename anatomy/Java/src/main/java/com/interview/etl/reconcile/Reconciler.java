package com.interview.etl.reconcile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 对账器：比对源与目标按主键汇总的金额，输出缺失与差异。
 * 差异值 = 源金额 - 目标金额。
 */
public final class Reconciler {

    private Reconciler() {
    }

    public static ReconResult reconcile(Map<String, BigDecimal> source,
                                        Map<String, BigDecimal> target) {
        List<String> missingInTarget = new ArrayList<>();
        List<String> missingInSource = new ArrayList<>();
        Map<String, BigDecimal> mismatches = new LinkedHashMap<>();

        for (Map.Entry<String, BigDecimal> entry : source.entrySet()) {
            BigDecimal targetValue = target.get(entry.getKey());
            if (targetValue == null) {
                missingInTarget.add(entry.getKey());
            } else if (entry.getValue().compareTo(targetValue) != 0) {
                mismatches.put(entry.getKey(), entry.getValue().subtract(targetValue));
            }
        }
        for (String key : target.keySet()) {
            if (!source.containsKey(key)) {
                missingInSource.add(key);
            }
        }
        return ReconResult.of(missingInTarget, missingInSource, mismatches);
    }
}
