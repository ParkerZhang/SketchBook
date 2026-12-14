import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.beans.Transient;

public class ShapeTest {

    @Test 
    public void testShape() {
        Shape shape = new Rectangle(5, 10, "Red");
        assertEquals("Rectangle color: Red", shape.description());
        assertEquals(50, shape.area());
        assertEquals(30, shape.perimeter());

        shape = new Circle(7, "Blue");
        assertEquals("Circle color: Blue", shape.description());
        assertEquals(Math.PI * 49, shape.area());
        assertEquals(2 * Math.PI * 7, shape.perimeter());
    }
    
    @Test 
    public void testMeasurable() {
        Measurable rectangle = new Rectangle(5, 10, "Red");
        assertEquals(50, rectangle.area());
        assertEquals(30, rectangle.perimeter());

        Measurable circle = new Circle(7, "Blue");
        assertEquals(Math.PI * 49, circle.area());
        assertEquals(2 * Math.PI * 7, circle.perimeter());
    }

}
