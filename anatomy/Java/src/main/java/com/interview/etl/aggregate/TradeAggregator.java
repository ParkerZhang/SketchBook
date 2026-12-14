package com.interview.etl.aggregate;

import com.interview.etl.model.Trade;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 交易数据聚合：演示用 Stream 做分组汇总。
 */
public final class TradeAggregator {

    private TradeAggregator() {
    }

    public static Map<String, BigDecimal> totalByAccount(List<Trade> trades) {
        return trades.stream().collect(Collectors.groupingBy(
                Trade::accountId,
                LinkedHashMap::new,
                Collectors.reducing(BigDecimal.ZERO, Trade::amount, BigDecimal::add)));
    }

    public static Map<String, BigDecimal> totalBySymbol(List<Trade> trades) {
        return trades.stream().collect(Collectors.groupingBy(
                Trade::symbol,
                LinkedHashMap::new,
                Collectors.reducing(BigDecimal.ZERO, Trade::amount, BigDecimal::add)));
    }

    public static Map<String, Long> countByAccount(List<Trade> trades) {
        return trades.stream().collect(Collectors.groupingBy(
                Trade::accountId,
                LinkedHashMap::new,
                Collectors.counting()));
    }

    public static List<Map.Entry<String, BigDecimal>> topAccounts(List<Trade> trades, int n) {
        return totalByAccount(trades).entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(n)
                .toList();
    }
}
