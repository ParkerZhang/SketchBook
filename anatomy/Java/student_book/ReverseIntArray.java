public class ReverseIntArray {

	public static void main(String[] args){

		System.out.println(java.util.Arrays.toString(reverse(new int[]{1,2,3})));
	}
	public static int[] reverse(int[] nums) {
		int len = nums.length;
		for ( int i = 0 ; i < len/2 ; i++) {

			int x = nums[i];
			nums[i] = nums[len-1-i];
			nums[len -1 -i ] = x;
		}
		return nums;
	}
}
