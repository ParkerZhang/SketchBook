public class HelloStringBuilder { 

	public static void main(String[] args) {

		StringBuilder builder = new StringBuilder();
		builder.append("Hello");
		builder.append(" StringBuilder!");
		System.out.printf("The length of \"%s\" is %d.\n",builder.toString(), builder.toString().length());
	}
}
