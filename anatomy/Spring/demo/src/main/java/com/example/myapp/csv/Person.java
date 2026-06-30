package com.example.myapp.csv;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class Person {

    @CsvColumn("Name")
    private String name;

    @CsvColumn("Age")
    private int age;

    public Person() {
    }

    public Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public static Person fromLine(String line) {
        var parts = line.split(",", -1);
        if (parts.length < 2) {
            throw new IllegalArgumentException(
                "Line must contain at least name and age: " + line);
        }
        var record = new Person();
        record.name = parts[0].trim();
        record.age = Integer.parseInt(parts[1].trim());
        return record;
    }

    public static List<Person> fromLines(List<String> lines) {
        return fromLines(lines, false);
    }

    public static List<Person> fromLines(List<String> lines, boolean hasHeader) {
        try (var stream = lines.stream()) {
            Stream<String> actual = hasHeader ? stream.skip(1) : stream;
            return actual.map(Person::fromLine).toList();
        }
    }

    public String toLine() {
        return name + "," + age;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Person that = (Person) o;
        return age == that.age && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, age);
    }
}
