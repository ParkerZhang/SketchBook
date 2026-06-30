package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class EmployeeTest {

    @Test
    void constructorSetsNameAndAge() {
        var e = new Employee("Alice", 28, "Toronto", "Engineer", 95000);
        assertEquals("Alice", e.getName());
        assertEquals(28, e.getAge());
        assertEquals("Toronto", e.getCity());
        assertEquals("Engineer", e.getOccupation());
        assertEquals(95000.0, e.getSalary(), 0.001);
    }

    @Test
    void toLineOutputsAllFields() {
        var e = new Employee("Bob", 35, "New York", "Manager", 110000);
        assertEquals("Bob,35,New York,Manager,110000.0", e.toLine());
    }

    @Test
    void setterAndGetterForCity() {
        var e = new Employee();
        e.setCity("London");
        assertEquals("London", e.getCity());
    }

    @Test
    void setterAndGetterForOccupation() {
        var e = new Employee();
        e.setOccupation("Analyst");
        assertEquals("Analyst", e.getOccupation());
    }

    @Test
    void setterAndGetterForSalary() {
        var e = new Employee();
        e.setSalary(73000);
        assertEquals(73000.0, e.getSalary(), 0.001);
    }

    @Test
    void inheritsPersonMethods() {
        var e = new Employee();
        e.setName("Charlie");
        e.setAge(42);
        assertEquals("Charlie", e.getName());
        assertEquals(42, e.getAge());
    }

    @Test
    void toLineInheritsNameAndAge() {
        var e = new Employee("Diana", 31, "London", "Analyst", 73000);
        assertTrue(e.toLine().startsWith("Diana,31"));
    }

    @Test
    void equalsBasedOnAllFields() {
        var a = new Employee("Eve", 29, "Paris", "Designer", 80000);
        var b = new Employee("Eve", 29, "Paris", "Designer", 80000);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void notEqualIfCityDiffers() {
        var a = new Employee("Eve", 29, "Paris", "Designer", 80000);
        var b = new Employee("Eve", 29, "Berlin", "Designer", 80000);
        assertNotEquals(a, b);
    }

    @Test
    void notEqualIfSalaryDiffers() {
        var a = new Employee("Eve", 29, "Paris", "Designer", 80000);
        var b = new Employee("Eve", 29, "Paris", "Designer", 85000);
        assertNotEquals(a, b);
    }

    @Test
    void notEqualIfNameDiffers() {
        var a = new Employee("Eve", 29, "Paris", "Designer", 80000);
        var b = new Employee("Adam", 29, "Paris", "Designer", 80000);
        assertNotEquals(a, b);
    }

    @Test
    void isInstanceOfPerson() {
        assertInstanceOf(Person.class, new Employee());
    }
}
