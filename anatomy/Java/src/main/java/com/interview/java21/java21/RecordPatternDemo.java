package com.interview.java21.java21;

record Point(int x, int y) {
}

public final class RecordPatternDemo {

    private RecordPatternDemo() {
    }

    public static boolean isOrigin(Point point) {
        return point instanceof Point(int x, int y) && x == 0 && y == 0;
    }

    public static int xCoordinate(Point point) {
        if (point instanceof Point(int x, int y)) {
            return x;
        }
        return Integer.MIN_VALUE;
    }
}
