import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.beans.Transient;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

public class ReverseIntArrayTest {

	@Test
	public void test2Elements() {    
		assertArrayEquals(ReverseIntArray.reverse(new int[] {1,2}),new int[]{2,1});
 
		
	}
	@Test
	public void test3Elements() {    
 
		assertArrayEquals(ReverseIntArray.reverse(new int[] {1,2,3}),new int[]{3,2,1});
		
	}
	
	@Test
	public  void test0Element() {
		assertArrayEquals(ReverseIntArray.reverse(new int[] {}),new int[]{});
	}
}
