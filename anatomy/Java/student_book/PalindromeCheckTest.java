import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

public class PalindromeCheckTest {

	@Test
	public void test() {
	
		assertEquals(PalindromeCheck.palindrome("Hello"),false);
		assertEquals(PalindromeCheck.palindrome("level"),true);
		assertEquals(PalindromeCheck.palindrome("Java"),false);
	}
	@Test 
	public void test2() {

	 	assertEquals(PalindromeCheck.palindrome("abba"),true);
	}
}
