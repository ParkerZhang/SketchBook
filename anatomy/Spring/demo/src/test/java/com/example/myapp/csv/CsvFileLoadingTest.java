package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvFileLoadingTest {

    private static final String PEOPLE = "/com/example/myapp/csv/people.csv";
    private static final String EMPLOYEES = "/com/example/myapp/csv/employees.csv";

    @Test
    void loadPersonAllRecords() {
        var people = CsvLoader.load(Person.class, PEOPLE);

        assertEquals(5, people.size());
        assertEquals("Alice", people.get(0).getName());
        assertEquals(28, people.get(0).getAge());
        assertEquals("Bob", people.get(1).getName());
        assertEquals(35, people.get(1).getAge());
        assertEquals("Charlie", people.get(2).getName());
        assertEquals(42, people.get(2).getAge());
        assertEquals("Diana", people.get(3).getName());
        assertEquals(31, people.get(3).getAge());
        assertEquals("Eve", people.get(4).getName());
        assertEquals(29, people.get(4).getAge());
    }

    @Test
    void loadPersonColumnOrder() {
        var names = CsvLoader.load(Person.class, PEOPLE)
            .stream().map(Person::getName).toList();
        assertEquals(List.of("Alice", "Bob", "Charlie", "Diana", "Eve"), names);
    }

    @Test
    void loadPersonMutable() {
        var people = CsvLoader.load(Person.class, PEOPLE);
        people.get(0).setName("Alice Smith");
        people.get(0).setAge(29);
        assertEquals("Alice Smith", people.get(0).getName());
        assertEquals(29, people.get(0).getAge());
    }

    @Test
    void loadPersonEquality() {
        var people = CsvLoader.load(Person.class, PEOPLE);
        assertEquals(Person.fromLine("Alice,28"), people.get(0));
        assertEquals(Person.fromLine("Bob,35"), people.get(1));
        assertNotEquals(people.get(0), people.get(1));
    }

    @Test
    void loadEmployeeAllRecords() {
        var employees = CsvLoader.load(Employee.class, EMPLOYEES);

        assertEquals(4, employees.size());
        assertEquals("Alice", employees.get(0).getName());
        assertEquals(28, employees.get(0).getAge());
        assertEquals("Toronto", employees.get(0).getCity());
        assertEquals("Engineer", employees.get(0).getOccupation());
        assertEquals(95000.0, employees.get(0).getSalary(), 0.001);

        assertEquals("Bob", employees.get(1).getName());
        assertEquals(35, employees.get(1).getAge());
        assertEquals("New York", employees.get(1).getCity());
        assertEquals("Manager", employees.get(1).getOccupation());
        assertEquals(110000.0, employees.get(1).getSalary(), 0.001);

        assertEquals("Charlie", employees.get(2).getName());
        assertEquals(42, employees.get(2).getAge());
        assertEquals("Vancouver", employees.get(2).getCity());
        assertEquals("Designer", employees.get(2).getOccupation());
        assertEquals(82000.0, employees.get(2).getSalary(), 0.001);

        assertEquals("Diana", employees.get(3).getName());
        assertEquals(31, employees.get(3).getAge());
        assertEquals("London", employees.get(3).getCity());
        assertEquals("Analyst", employees.get(3).getOccupation());
        assertEquals(73000.0, employees.get(3).getSalary(), 0.001);
    }

    @Test
    void loadEmployeeInheritance() {
        var employees = CsvLoader.load(Employee.class, EMPLOYEES);
        assertInstanceOf(Person.class, employees.get(0));
        assertInstanceOf(Employee.class, employees.get(0));
        assertEquals("Alice", employees.get(0).getName());
        assertEquals(28, employees.get(0).getAge());
    }

    @Test
    void loadEmployeeEquality() {
        var employees = CsvLoader.load(Employee.class, EMPLOYEES);
        assertEquals(employees.get(0), employees.get(0));
        assertNotEquals(employees.get(0), employees.get(1));
    }

    @Test
    void loadProfileFromPeopleNullFields() {
        var records = CsvLoader.load(Profile.class, PEOPLE);
        assertEquals(5, records.size());
        var first = records.get(0);
        assertEquals("Alice", first.getName());
        assertEquals(28, first.getAge());
        assertNull(first.getCity());
        assertNull(first.getOccupation());
    }

    @Test
    void loadProfileFromEmployeesSocialFieldsOnly() {
        var records = CsvLoader.load(Profile.class, EMPLOYEES);
        assertEquals(4, records.size());
        var first = records.get(0);
        assertEquals("Alice", first.getName());
        assertEquals(28, first.getAge());
        assertEquals("Toronto", first.getCity());
        assertEquals("Engineer", first.getOccupation());
    }

    @Test
    void loadProfileNoSalaryField() {
        var first = CsvLoader.load(Profile.class, EMPLOYEES).get(0);
        assertThrows(NoSuchMethodException.class,
            () -> first.getClass().getMethod("getSalary"));
    }
}
