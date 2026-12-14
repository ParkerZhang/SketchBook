import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.beans.Transient;

public class StudentTest {
    @Test
    public void testStudentCreation() {
        Student student = new Student (" Ann Smith ", 20, 3.5);
        assertEquals("Ann Smith", student.getName());
        assertEquals(20, student.getAge());
        assertEquals(3.5, student.getGPA());
        assertThrows(IllegalArgumentException.class, () -> new Student("", 20, 3.5));
    }

    @Test
    public void testSetters() {
        Student s = new Student("Ann", 20,3.5);
        s.setName("Bob");
        s.setAge(21);
        s.setGPA(3.9);
        assertEquals("Bob", s.getName());
        assertEquals(21, s.getAge());
        assertEquals(3.9, s.getGPA());
    }

    @Test 
    public void testValidation() {
        Student s = new Student("Ann", 20, 3.5);
        assertThrows(IllegalArgumentException.class, () -> s.setName(""));
        assertThrows(IllegalArgumentException.class, () -> s.setAge(-1));
        assertThrows(IllegalArgumentException.class, () -> s.setGPA(4.5));
    }
}
