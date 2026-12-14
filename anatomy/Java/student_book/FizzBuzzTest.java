import org.junit.jupiter.api.Test; 
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.beans.Transient;

public class FizzBuzzTest {
    
    @Test
    public void testFizzBuzz() {
        assertEquals("Fizz", FizzBuzz.fizzBuzz(3));
        assertEquals("Buzz", FizzBuzz.fizzBuzz(5));
        assertEquals("FizzBuzz", FizzBuzz.fizzBuzz(15));
        assertEquals("7", FizzBuzz.fizzBuzz(7));
    }       
    
}
