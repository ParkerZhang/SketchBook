import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class FactorialTest {

	@Test
	public void testIterative(){

		assertEquals(Factorial.factorialIterative(5),120);
		assertEquals(Factorial.factorialIterative(0),1);
		
	}

	@Test
	public void testRecursive(){

		assertEquals(Factorial.factorialRecursive(5),120);
		assertEquals(Factorial.factorialRecursive(0),1);
	}
}
