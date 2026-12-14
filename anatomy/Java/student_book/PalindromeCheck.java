public class PalindromeCheck {

	public static void main(String [] args){
		System.out.println("Is 'racecar' a palindrome? " + palindrome("racecar"));
		System.out.println("Is 'hello' a palindrome? " + palindrome("hello"));
	}
	public static boolean palindrome(String word) {
		boolean result = true;
		int len = word.length();
		for (int i = 0 ; i < len/2; i++)
			if (word.charAt(i) != word.charAt(len-1 -i)) {
				result = false;
				break;
			}
		return result;
	}	
}
