package com.interview.etl.clean;

import com.interview.etl.model.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorsTest {

    @Test
    void flagsBlankAndNonPositive() {
        List<Validators.Rule> rules = List.of(
                Validators.notBlank("id"),
                Validators.positiveDecimal("amount"));
        List<ValidationError> errors = Validators.validate(Row.of("id", " ", "amount", "-5"), rules);
        assertEquals(2, errors.size());
    }

    @Test
    void passesValidRow() {
        List<Validators.Rule> rules = List.of(
                Validators.notBlank("id"),
                Validators.positiveDecimal("amount"));
        assertTrue(Validators.validate(Row.of("id", "1", "amount", "10"), rules).isEmpty());
    }

    @Test
    void matchesRegex() {
        Validators.Rule rule = Validators.matches("cc", "[A-Z]{3}", "必须是3位大写");
        assertTrue(Validators.validate(Row.of("cc", "USD"), List.of(rule)).isEmpty());
        assertFalse(Validators.validate(Row.of("cc", "usd"), List.of(rule)).isEmpty());
    }
}
