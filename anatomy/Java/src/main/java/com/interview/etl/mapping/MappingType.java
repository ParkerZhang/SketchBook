package com.interview.etl.mapping;

/**
 * 数据映射类型。
 */
public enum MappingType {
    /** 一对一直接映射 */
    DIRECT,
    /** 常量填充 */
    CONSTANT,
    /** 多字段拼接 */
    CONCAT,
    /** 查参考表翻译 */
    LOOKUP,
    /** 派生/计算 */
    DERIVED,
    /** 条件映射 */
    CONDITIONAL
}
