package com.interview.etl.pipeline;

import com.interview.etl.model.Row;

/**
 * 转换阶段：处理单条记录。返回 {@code null} 表示跳过该记录（例如重复数据）。
 */
@FunctionalInterface
public interface RecordProcessor {

    Row process(Row row) throws Exception;
}
