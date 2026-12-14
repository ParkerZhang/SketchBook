public class Rectangle extends Shape {
     private double width;
     private double height;

     public Rectangle(double width, double height, String color)  {
            super(color);
            setWidth(width);
            setHeight(height);
     }

     public void setWidth(double width) {
            if (width <0) throw new IllegalArgumentException("Width cannot be negative");
            this.width = width;
     }

     public void setHeight(double height) {
            if( height <0 ) throw new IllegalArgumentException("Height cannot be negative");
            this.height = height;
     }
     public double getWidth() {
            return width;
     }

     public double getHeight() {
            return height;
     }
     @Override 
     public double area() {
            return width * height;
     }

     @Override 
     public double perimeter() {
            return 2 * (width + height);
     }
 }