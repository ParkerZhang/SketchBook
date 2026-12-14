package com.interview.etl.clean;

/**
 * 一条校验错误。
 */
public record ValidationError(String field, String message, String value) {

    @Override
    public String toString() {
        return field + ": " + message + " (值=" + value + ")";
    }
}
