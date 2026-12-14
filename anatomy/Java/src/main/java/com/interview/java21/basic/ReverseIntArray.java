package com.interview.java21.basic;

public final class ReverseIntArray {
    private ReverseIntArray() {
    }

    public static int[] reverse(int[] nums) {
        int[] result = new int[nums.length];
        for (int i = 0; i < nums.length; i++) {
            result[i] = nums[nums.length - 1 - i];
        }
        return result;
    }
}
