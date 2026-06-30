package com.example.myapp.csv;

import java.util.Objects;

public class Employee extends Person {

    @CsvColumn("City")
    private String city;

    @CsvColumn("Occupation")
    private String occupation;

    @CsvColumn("Salary")
    private double salary;

    public Employee() {
    }

    public Employee(String name, int age, String city, String occupation, double salary) {
        super(name, age);
        this.city = city;
        this.occupation = occupation;
        this.salary = salary;
    }

    @Override
    public String toLine() {
        return getName() + "," + getAge() + "," + city + "," + occupation + "," + salary;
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

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        this.salary = salary;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        Employee that = (Employee) o;
        return Double.compare(that.salary, salary) == 0
            && Objects.equals(city, that.city)
            && Objects.equals(occupation, that.occupation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), city, occupation, salary);
    }
}
