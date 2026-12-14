public class CircleArea {

	private static final float PI = 3.14f;
	private static final float radius = 5.0f;

	public static void main ( String [] args) {

		double area = PI * Math.pow(radius,2);
		System.out.printf("面积 : %.2f\n", area);
	}
}
