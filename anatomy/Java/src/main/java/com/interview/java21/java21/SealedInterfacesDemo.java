package com.interview.java21.java21;

public final class SealedInterfacesDemo {

    private SealedInterfacesDemo() {
    }

    public static double area(Shape shape) {
        return switch (shape) {
            case Circle circle -> Math.PI * circle.radius() * circle.radius();
            case Rectangle rectangle -> rectangle.width() * rectangle.height();
        };
    }
}
