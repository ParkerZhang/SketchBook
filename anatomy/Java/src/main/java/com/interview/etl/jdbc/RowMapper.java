package com.interview.etl.jdbc;

import com.interview.etl.model.Row;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 把 ResultSet 当前行映射为 Row。
 */
@FunctionalInterface
public interface RowMapper {

    Row map(ResultSet rs) throws SQLException;
}
