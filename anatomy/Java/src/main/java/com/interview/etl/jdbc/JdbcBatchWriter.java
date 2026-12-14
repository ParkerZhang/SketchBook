package com.interview.etl.jdbc;

import com.interview.etl.model.Row;
import com.interview.etl.pipeline.RecordWriter;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.function.BiConsumer;

/**
 * JDBC 批量写入器：按 batchSize 累积后批量提交，大幅优于逐条插入。
 * 连接由调用方管理，本类只负责语句与批次。
 */
public final class JdbcBatchWriter implements RecordWriter {

    private final PreparedStatement statement;
    private final int batchSize;
    private final BiConsumer<PreparedStatement, Row> binder;
    private int pending = 0;

    public JdbcBatchWriter(Connection connection, String sql, int batchSize,
                           BiConsumer<PreparedStatement, Row> binder) throws SQLException {
        this.statement = connection.prepareStatement(sql);
        this.batchSize = batchSize;
        this.binder = binder;
    }

    @Override
    public void write(Row row) throws Exception {
        binder.accept(statement, row);
        statement.addBatch();
        if (++pending >= batchSize) {
            flush();
        }
    }

    @Override
    public void flush() throws SQLException {
        if (pending > 0) {
            statement.executeBatch();
            pending = 0;
        }
    }

    @Override
    public void close() throws SQLException {
        try {
            flush();
        } finally {
            statement.close();
        }
    }
}
