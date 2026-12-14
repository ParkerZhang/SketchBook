package com.interview.etl.app;

import com.interview.etl.aggregate.TradeAggregator;
import com.interview.etl.clean.DataCleaner;
import com.interview.etl.clean.ValidationError;
import com.interview.etl.clean.Validators;
import com.interview.etl.csv.CsvWriter;
import com.interview.etl.mapping.MappingEngine;
import com.interview.etl.mapping.MappingSpec;
import com.interview.etl.mapping.Mappings;
import com.interview.etl.model.Row;
import com.interview.etl.model.Trade;
import com.interview.etl.pipeline.CollectingWriter;
import com.interview.etl.pipeline.CsvRecordReader;
import com.interview.etl.pipeline.DeduplicatingProcessor;
import com.interview.etl.pipeline.EtlPipeline;
import com.interview.etl.pipeline.PipelineStats;
import com.interview.etl.pipeline.RecordProcessor;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 端到端 CSV ETL 演示：读取 -> 映射 -> 清洗 -> 校验（去重）-> 写出 -> 聚合。
 * 运行：{@code mvn -q exec:java -Dexec.mainClass=com.interview.etl.app.EtlDemo}
 * 或直接在 IDE 中运行 main 方法。
 */
public final class EtlDemo {

    private EtlDemo() {
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("etl-demo");
        Path source = dir.resolve("trades_raw.csv");
        Path output = dir.resolve("trades_clean.csv");

        String csv = """
                trade_id,account_id,symbol,amount,trade_date,currency
                T001, ACC-1, AAPL,"1,250.50", 2026-01-05, usd
                T002, ACC-1, MSFT, 800.00, 2026-01-06, USD
                T002, ACC-1, MSFT, 800.00, 2026-01-06, USD
                T003, ACC-2, GOOG, 300, 2026-01-07, USD
                , ACC-3, TSLA, 500, 2026-01-08, USD
                """;
        Files.writeString(source, csv);

        Map<String, String> currencyNames = Map.of(
                "USD", "美元", "CNY", "人民币", "EUR", "欧元");

        MappingSpec spec = new MappingSpec(List.of(
                Mappings.direct("tradeId", "trade_id"),
                Mappings.upper("accountId", "account_id"),
                Mappings.upper("symbol", "symbol"),
                Mappings.derived("amount", List.of("amount"), row -> {
                    try {
                        return DataCleaner.parseAmount(row.getOrEmpty("amount")).toPlainString();
                    } catch (Exception e) {
                        return "0";
                    }
                }),
                Mappings.derived("tradeDate", List.of("trade_date"), row -> {
                    try {
                        return DataCleaner.normalizeDate(row.get("trade_date"), "yyyy-MM-dd", "yyyy-MM-dd");
                    } catch (Exception e) {
                        return row.getOrEmpty("trade_date");
                    }
                }),
                Mappings.derived("currency", List.of("currency"), row -> {
                    String code = row.getOrEmpty("currency").trim().toUpperCase();
                    return currencyNames.getOrDefault(code, "未知");
                }),
                Mappings.constant("loaded", "true")));

        MappingEngine engine = new MappingEngine(spec);
        List<Validators.Rule> rules = List.of(
                Validators.notBlank("tradeId"),
                Validators.positiveDecimal("amount"));

        RecordProcessor base = row -> {
            Row mapped = DataCleaner.trimAll(engine.map(row));
            List<ValidationError> errors = Validators.validate(mapped, rules);
            if (!errors.isEmpty()) {
                throw new IllegalArgumentException(errors.toString());
            }
            return mapped;
        };
        RecordProcessor processor = new DeduplicatingProcessor(base, row -> row.getOrEmpty("trade_id"));

        CollectingWriter collector = new CollectingWriter();
        EtlPipeline pipeline = new EtlPipeline(new CsvRecordReader(source), processor, collector,
                (row, ex) -> System.err.println("坏数据: " + row + " 原因: " + ex.getMessage()));

        PipelineStats stats = pipeline.run();
        System.out.println(stats);
        System.out.println("处理后数据:");
        collector.rows().forEach(System.out::println);

        try (CsvWriter writer = new CsvWriter(output, List.of(
                "tradeId", "accountId", "symbol", "amount", "tradeDate", "currency", "loaded"))) {
            for (Row row : collector.rows()) {
                writer.writeRow(row);
            }
        }
        System.out.println("已写出: " + output);

        List<Trade> trades = collector.rows().stream().map(EtlDemo::toTrade).toList();
        System.out.println("按账户汇总: " + TradeAggregator.totalByAccount(trades));
        System.out.println("按代码汇总: " + TradeAggregator.totalBySymbol(trades));
    }

    private static Trade toTrade(Row row) {
        return new Trade(
                row.getOrEmpty("tradeId"),
                row.getOrEmpty("accountId"),
                row.getOrEmpty("symbol"),
                new BigDecimal(row.getOrEmpty("amount")),
                LocalDate.parse(row.getOrEmpty("tradeDate")),
                row.getOrEmpty("currency"));
    }
}
