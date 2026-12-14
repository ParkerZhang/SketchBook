package com.interview.etl.jdbc;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JdbcBatchWriterTest {

    @Test
    void writesBatchAndReadsBackWithPaging() throws Exception {
        try (Connection conn = H2Database.connect("test_batch")) {
            H2Database.execute(conn,
                    "DROP TABLE IF EXISTS t",
                    "CREATE TABLE t(id VARCHAR(10), amt DECIMAL(10,2))");

            List<Row> rows = List.of(
                    Row.of("id", "1", "amt", "10.00"),
                    Row.of("id", "2", "amt", "20.50"),
                    Row.of("id", "3", "amt", "30.00"));

            try (JdbcBatchWriter writer = new JdbcBatchWriter(conn,
                    "INSERT INTO t(id, amt) VALUES (?, ?)", 2, (ps, row) -> {
                        try {
                            ps.setString(1, row.getOrEmpty("id"));
                            ps.setBigDecimal(2, new BigDecimal(row.getOrEmpty("amt")));
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    })) {
                for (Row row : rows) {
                    writer.write(row);
                }
            }

            List<String> ids = new ArrayList<>();
            try (JdbcPagingReader reader = new JdbcPagingReader(conn,
                    "SELECT id FROM t ORDER BY id LIMIT ? OFFSET ?", 2,
                    rs -> Row.of("id", rs.getString("id")))) {
                while (reader.hasNext()) {
                    ids.add(reader.next().get("id"));
                }
            }

            assertEquals(List.of("1", "2", "3"), ids);
        }
    }
}
