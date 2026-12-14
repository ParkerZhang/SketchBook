package com.interview.etl.reconcile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 对账结果：缺失记录、金额差异、是否平衡。
 */
public record ReconResult(
        List<String> missingInTarget,
        List<String> missingInSource,
        Map<String, BigDecimal> amountMismatches,
        boolean balanced) {

    public static ReconResult of(List<String> missingInTarget,
                                 List<String> missingInSource,
                                 Map<String, BigDecimal> amountMismatches) {
        boolean balanced = missingInTarget.isEmpty()
                && missingInSource.isEmpty()
                && amountMismatches.isEmpty();
        return new ReconResult(List.copyOf(missingInTarget), List.copyOf(missingInSource),
                Map.copyOf(amountMismatches), balanced);
    }
}
