package com.interview.etl.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * 交易记录：ETL 中常见的领域模型示例（金额使用 BigDecimal 保证精度）。
 */
public record Trade(
        String tradeId,
        String accountId,
        String symbol,
        BigDecimal amount,
        LocalDate tradeDate,
        String currency) {

    public Trade {
        Objects.requireNonNull(tradeId, "tradeId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(tradeDate, "tradeDate");
        Objects.requireNonNull(currency, "currency");
    }
}
