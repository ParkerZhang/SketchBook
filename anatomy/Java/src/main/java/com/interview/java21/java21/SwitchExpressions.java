package com.interview.java21.java21;

enum Day {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY
}

public final class SwitchExpressions {

    private SwitchExpressions() {
    }

    public static boolean isWorkday(Day day) {
        return switch (day) {
            case MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY -> true;
            case SATURDAY, SUNDAY -> false;
        };
    }

    public static String describe(int statusCode) {
        return switch (statusCode) {
            case 200, 201 -> "success";
            case 400, 401, 403, 404 -> "client error";
            case 500, 502, 503 -> "server error";
            default -> "unknown";
        };
    }
}
