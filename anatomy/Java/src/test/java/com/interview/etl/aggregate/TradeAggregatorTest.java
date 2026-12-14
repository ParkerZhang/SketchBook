package com.interview.etl.aggregate;

import com.interview.etl.model.Trade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TradeAggregatorTest {

    private final List<Trade> trades = List.of(
            trade("T1", "A", "AAPL", "100"),
            trade("T2", "A", "MSFT", "50"),
            trade("T3", "B", "AAPL", "25"));

    private static Trade trade(String id, String account, String symbol, String amount) {
        return new Trade(id, account, symbol, new BigDecimal(amount),
                LocalDate.of(2026, 1, 5), "USD");
    }

    @Test
    void totalByAccount() {
        assertEquals(Map.of("A", new BigDecimal("150"), "B", new BigDecimal("25")),
                TradeAggregator.totalByAccount(trades));
    }

    @Test
    void totalBySymbol() {
        assertEquals(new BigDecimal("125"),
                TradeAggregator.totalBySymbol(trades).get("AAPL"));
    }

    @Test
    void topAccounts() {
        var top = TradeAggregator.topAccounts(trades, 1);
        assertEquals("A", top.get(0).getKey());
    }

    @Test
    void countByAccount() {
        assertEquals(Map.of("A", 2L, "B", 1L), TradeAggregator.countByAccount(trades));
    }
}
