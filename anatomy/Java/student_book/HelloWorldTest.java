
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class HelloWorldTest {

	@Test
	public void testMainOutput() {

		ByteArrayOutputStream output = new ByteArrayOutputStream(); 
		PrintStream originalOut = System.out;

		System.setOut(new PrintStream(output)); 
		HelloWorld.main(new String[] {});
		assertEquals("你好, Java!", output.toString().trim());
		System.setOut(originalOut);
	}
}
