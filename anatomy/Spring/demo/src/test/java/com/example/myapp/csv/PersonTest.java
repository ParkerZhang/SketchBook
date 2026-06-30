package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PersonTest {

    @Test
    void fromLineParsesNameAndAge() {
        var record = Person.fromLine("Alice,28");
        assertEquals("Alice", record.getName());
        assertEquals(28, record.getAge());
    }

    @Test
    void toLineOutputsCommaSeparatedValues() {
        var record = new Person();
        record.setName("Bob");
        record.setAge(35);
        assertEquals("Bob,35", record.toLine());
    }

    @Test
    void fromLineTrimsWhitespace() {
        var record = Person.fromLine("  Charlie , 42 ");
        assertEquals("Charlie", record.getName());
        assertEquals(42, record.getAge());
    }

    @Test
    void fromLineHandlesEmptyName() {
        var record = Person.fromLine(",25");
        assertEquals("", record.getName());
        assertEquals(25, record.getAge());
    }

    @Test
    void fromLineThrowsOnMissingAge() {
        assertThrows(IllegalArgumentException.class,
            () -> Person.fromLine("Eve"));
    }

    @Test
    void fromLineThrowsOnNonNumericAge() {
        assertThrows(NumberFormatException.class,
            () -> Person.fromLine("Eve,young"));
    }

    @Test
    void recordsEqualBasedOnNameAndAge() {
        var a = Person.fromLine("Frank,50");
        var b = Person.fromLine("Frank,50");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void readFromFileReturnsAllRecords() {
        var lines = List.of(
            "Grace,22",
            "Hank,45",
            "Ivy,31"
        );
        var records = Person.fromLines(lines);
        assertEquals(3, records.size());
        assertEquals("Grace", records.get(0).getName());
        assertEquals(45, records.get(1).getAge());
    }

    @Test
    void fromLinesSkipsHeaderIfPresent() {
        var lines = List.of(
            "Name,Age",
            "Jack,27"
        );
        var records = Person.fromLines(lines, true);
        assertEquals(1, records.size());
        assertEquals("Jack", records.get(0).getName());
    }
}
