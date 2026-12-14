package com.interview.etl.app;

import com.interview.etl.jdbc.H2Database;
import com.interview.etl.jdbc.JdbcBatchWriter;
import com.interview.etl.jdbc.JdbcPagingReader;
import com.interview.etl.model.Row;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

/**
 * JDBC 批量写入 + 分页读取演示（H2 内存数据库）。
 */
public final class JdbcEtlDemo {

    private JdbcEtlDemo() {
    }

    public static void main(String[] args) throws Exception {
        try (Connection conn = H2Database.connect("etl_demo")) {
            H2Database.execute(conn,
                    "DROP TABLE IF EXISTS trade",
                    "CREATE TABLE trade (trade_id VARCHAR(20) PRIMARY KEY, "
                            + "account_id VARCHAR(20), amount DECIMAL(18,2))");

            List<Row> sourceRows = List.of(
                    Row.of("trade_id", "T1", "account_id", "A1", "amount", "100.00"),
                    Row.of("trade_id", "T2", "account_id", "A1", "amount", "250.50"),
                    Row.of("trade_id", "T3", "account_id", "A2", "amount", "80.00"));

            try (JdbcBatchWriter writer = new JdbcBatchWriter(conn,
                    "INSERT INTO trade(trade_id, account_id, amount) VALUES (?, ?, ?)",
                    2,
                    (ps, row) -> {
                        try {
                            ps.setString(1, row.getOrEmpty("trade_id"));
                            ps.setString(2, row.getOrEmpty("account_id"));
                            ps.setBigDecimal(3, new BigDecimal(row.getOrEmpty("amount")));
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    })) {
                for (Row row : sourceRows) {
                    writer.write(row);
                }
            }

            System.out.println("分页读取结果:");
            try (JdbcPagingReader reader = new JdbcPagingReader(
                    conn,
                    "SELECT trade_id, account_id, amount FROM trade "
                            + "ORDER BY trade_id LIMIT ? OFFSET ?",
                    2,
                    rs -> Row.of(
                            "trade_id", rs.getString("trade_id"),
                            "account_id", rs.getString("account_id"),
                            "amount", rs.getBigDecimal("amount").toPlainString()))) {
                while (reader.hasNext()) {
                    System.out.println(reader.next());
                }
            }
        }
    }
}
