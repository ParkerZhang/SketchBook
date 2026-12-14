public class SwitchYieldExample {
    public static void main(String[] args) {
        String day = "MONDAY";

        int number = switch (day) {
            case "MONDAY": yield 1;
            case "TUESDAY": yield 2;
            default: yield 0;
        };

        System.out.println(number);
    }
}
