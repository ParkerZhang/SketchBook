package com.example.myapp.csv;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ProfileLoaderTest {

    private static final String PEOPLE_CSV = "/com/example/myapp/csv/people.csv";
    private static final String EMPLOYEES_CSV = "/com/example/myapp/csv/employees.csv";

    @Test
    void buildProfilesMergesPersonAndEmployeeData() {
        var people = CsvLoader.load(Person.class, PEOPLE_CSV);
        var employees = CsvLoader.load(Employee.class, EMPLOYEES_CSV);
        var profiles = ProfileLoader.buildProfiles(people, employees);

        assertEquals(5, profiles.size());

        var alice = profiles.get(0);
        assertEquals("Alice", alice.getName());
        assertEquals(28, alice.getAge());
        assertEquals("Toronto", alice.getCity());
        assertEquals("Engineer", alice.getOccupation());

        var eve = profiles.get(4);
        assertEquals("Eve", eve.getName());
        assertEquals(29, eve.getAge());
        assertNull(eve.getCity());
        assertNull(eve.getOccupation());
    }

    @Test
    void buildProfilesPersonWithNoEmployeeGetsNullFields() {
        var people = List.of(new Person("Zara", 40));
        var employees = CsvLoader.load(Employee.class, EMPLOYEES_CSV);
        var profiles = ProfileLoader.buildProfiles(people, employees);

        assertEquals(1, profiles.size());
        assertEquals("Zara", profiles.get(0).getName());
        assertEquals(40, profiles.get(0).getAge());
        assertNull(profiles.get(0).getCity());
        assertNull(profiles.get(0).getOccupation());
    }

    @Test
    void buildProfilesEmptyLists() {
        assertTrue(ProfileLoader.buildProfiles(List.of(), List.of()).isEmpty());
    }
}
