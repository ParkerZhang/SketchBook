public class FizzBuzz {

	public static void main(String[] args) {
		System.out.printf("(");
		for ( int i = 1 ;i<=100; i ++ )
			System.out.printf(fizzBuzz(i)+ " ");
		System.out.println(")");

	}

	public static String fizzBuzz(int i) {
		if (i % 15 == 0 ) return "FizzBuzz"; 
		if (i % 5  == 0 ) return "Buzz";
		if (i % 3  == 0 ) return "Fizz"; 
		return Integer.toString(i);
	}

}
