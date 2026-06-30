package com.example.myapp.csv;

import java.util.Objects;

public class Profile {

    @CsvColumn("Name")
    private String name;

    @CsvColumn("Age")
    private int age;

    @CsvColumn("City")
    private String city;

    @CsvColumn("Occupation")
    private String occupation;

    public Profile() {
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

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Profile that = (Profile) o;
        return age == that.age
            && Objects.equals(name, that.name)
            && Objects.equals(city, that.city)
            && Objects.equals(occupation, that.occupation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, age, city, occupation);
    }
}
