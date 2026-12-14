package com.interview.java21.datastructures.hashmap;

import java.util.HashMap;
import java.util.Map;

public final class TwoSum {

    private TwoSum() {
    }

    /**
     * Returns indices of the two numbers that add up to the target, or {@code null} if none exist.
     */
    public static int[] twoSum(int[] nums, int target) {
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < nums.length; i++) {
            int complement = target - nums[i];
            if (seen.containsKey(complement)) {
                return new int[]{seen.get(complement), i};
            }
            seen.put(nums[i], i);
        }
        return null;
    }
}
