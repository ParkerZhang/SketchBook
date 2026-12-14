public class Student{

	private String name;
	private int age;
	private double gpa;

	public Student(String name, int age, double gpa) throws IllegalArgumentException {
		setName(name);
		setAge(age) ;
		setGPA(gpa) ;
	}

	public void setName(String name) {
		if (name == null || name.trim().isEmpty()) {
			throw new IllegalArgumentException("Invalid Name");
		}
		this.name = name.trim();
	}

	public void setAge(int age) {
		if (age < 0) {
			throw new IllegalArgumentException("Invalid Age");
		}
		this.age = age;
	}

	public void setGPA(double gpa) {
		if (gpa < 0.0 || gpa > 4.0) {
			throw new IllegalArgumentException("Invalid GPA");
		}
		this.gpa = gpa;
	}

	public String getName() {
		return name;
	}

	public int getAge() {
		return age;
	}     

	public double getGPA() {
		return gpa;
	}

}
