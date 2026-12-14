public abstract class Shape implements Measurable {

    private String color;
    public void setColor(String color) {
        this.color = color;
    }
    public String getColor() {
        return color;
    }

    public abstract double area();
    public abstract double perimeter();
    public String description() {
        return getClass().getSimpleName() + " color: " + color;
    }


    public Shape(String color) {
        this.color = color;
    }

}
