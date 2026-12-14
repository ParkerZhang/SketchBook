import static org.junit.jupiter.api.Assertions.assertEquals;
import java.io.PrintStream;
import java.io.ByteArrayOutputStream;
import org.junit.jupiter.api.Test;

public class HelloStringBuilderTest {

	@Test
	public void testStringBuilder() {

		PrintStream original = System.out;
		ByteArrayOutputStream output = new ByteArrayOutputStream();

		System.setOut(new PrintStream(output));
		HelloStringBuilder.main(new String[0]);
		assertEquals("The length of \"Hello StringBuilder!\" is 20." , output.toString().trim());
	}

}
