public class GradeClassifier {

	public static void main(String[] args) {

		int score = 55;
		int day = 3;

		if (score >= 90) 
			System.out.println("成绩 : A");
		else if (score >=80)
			System.out.println("成绩 : B");
		else if (score >=70)
			System.out.println("成绩 : C");
		else if (score >=60)
			System.out.println("成绩 : D");
		else 
			System.out.println("成绩 : F");
 		System.out.println("成绩 : " + ((score >= 60)? "Pass" : "Fail"));
		
		switch (day) {
			case 1 -> System.out.println("Monday");
			case 2 -> System.out.println("Tuesday");
			case 3 -> System.out.println("Wednesday");
			default -> System.out.println("Other day");
		}
	}
}

