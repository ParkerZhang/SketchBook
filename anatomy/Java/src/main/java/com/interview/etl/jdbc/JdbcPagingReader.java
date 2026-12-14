package com.interview.etl.jdbc;

import com.interview.etl.model.Row;
import com.interview.etl.pipeline.RecordReader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC 分页读取器：通过 LIMIT ? OFFSET ? 分页拉取，避免一次性查询全部数据。
 * 传入的 SQL 必须以 {@code LIMIT ? OFFSET ?} 结尾。
 */
public final class JdbcPagingReader implements RecordReader {

    private final Connection connection;
    private final String sql;
    private final int pageSize;
    private final RowMapper mapper;
    private final List<Row> buffer = new ArrayList<>();
    private int offset = 0;
    private int index = 0;
    private boolean exhausted = false;

    public JdbcPagingReader(Connection connection, String sql, int pageSize, RowMapper mapper) {
        this.connection = connection;
        this.sql = sql;
        this.pageSize = pageSize;
        this.mapper = mapper;
    }

    private void fill() throws SQLException {
        buffer.clear();
        index = 0;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, pageSize);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    buffer.add(mapper.map(rs));
                }
            }
        }
        if (buffer.isEmpty()) {
            exhausted = true;
        } else {
            offset += pageSize;
        }
    }

    @Override
    public boolean hasNext() {
        if (index < buffer.size()) {
            return true;
        }
        if (exhausted) {
            return false;
        }
        try {
            fill();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return index < buffer.size();
    }

    @Override
    public Row next() {
        return buffer.get(index++);
    }
}
