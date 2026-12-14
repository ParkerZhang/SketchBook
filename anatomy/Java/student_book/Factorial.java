
public class Factorial {

	public static int factorialIterative(int n) {
		int result = 1 ;
		for( int i = 1 ; i <= n; i++)  
			result *=i;
		return result;
	}

	public static int factorialRecursive(int n) {
		if ( n <= 1) 
			return 1;
		else 
			return factorialRecursive(n-1) * n;
	}
}
