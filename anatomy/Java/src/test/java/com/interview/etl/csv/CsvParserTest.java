package com.interview.etl.csv;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvParserTest {

    @Test
    void parsesSimpleLine() {
        assertEquals(List.of("a", "b", "c"), CsvParser.parseLine("a,b,c"));
    }

    @Test
    void parsesQuotedFieldWithComma() {
        assertEquals(List.of("a", "x,y", "c"), CsvParser.parseLine("a,\"x,y\",c"));
    }

    @Test
    void parsesEscapedQuotes() {
        assertEquals(List.of("he said \"hi\""), CsvParser.parseLine("\"he said \"\"hi\"\"\""));
    }

    @Test
    void roundTripsThroughToLine() {
        List<String> fields = List.of("a", "x,y", "he said \"hi\"");
        assertEquals(fields, CsvParser.parseLine(CsvParser.toLine(fields)));
    }
}
