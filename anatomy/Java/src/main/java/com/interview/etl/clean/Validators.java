package com.interview.etl.clean;

import com.interview.etl.model.Row;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * 行级校验器：规则驱动，返回所有校验失败的字段。
 */
public final class Validators {

    private Validators() {
    }

    public record Rule(String field, Predicate<String> test, String message) {
    }

    public static List<ValidationError> validate(Row row, List<Rule> rules) {
        List<ValidationError> errors = new ArrayList<>();
        for (Rule rule : rules) {
            String value = row.getOrEmpty(rule.field());
            if (!rule.test().test(value)) {
                errors.add(new ValidationError(rule.field(), rule.message(), value));
            }
        }
        return errors;
    }

    public static Rule notBlank(String field) {
        return new Rule(field, v -> v != null && !v.isBlank(), "不能为空");
    }

    public static Rule positiveDecimal(String field) {
        return new Rule(field, v -> {
            try {
                return new BigDecimal(v.trim()).signum() > 0;
            } catch (NumberFormatException e) {
                return false;
            }
        }, "必须是正数");
    }

    public static Rule matches(String field, String regex, String message) {
        Pattern pattern = Pattern.compile(regex);
        return new Rule(field, v -> pattern.matcher(v).matches(), message);
    }
}
