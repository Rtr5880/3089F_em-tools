import java.util.Locale;
import java.util.Scanner;

/** Asks for the inputs in the console version. */
public class InputUtils {
    public static SimulationParameters readUserInputs(double defaultFrequency) {
        Scanner scanner = new Scanner(System.in).useLocale(Locale.US);
        double powerV = ask(scanner, "Transmit power, V polarisation (W): ");
        double powerH = ask(scanner, "Transmit power, H polarisation (W): ");
        double phase = ask(scanner, "Phase shift of H relative to V (degrees): ");
        double frequency = ask(scanner, String.format(Locale.US,
            "Frequency (MHz), or 0 to use the antenna file's %.3f MHz: ", defaultFrequency / 1e6)) * 1e6;
        double rxX = ask(scanner, "Receiver x (m): ");
        double rxZ = ask(scanner, "Receiver z (m): ");
        int bounces = (int) ask(scanner, "Maximum reflections per path (1 to 3): ");
        return new SimulationParameters(powerV, powerH, phase, frequency == 0 ? defaultFrequency : frequency,
            rxX, rxZ, bounces);
    }

    private static double ask(Scanner scanner, String question) {
        System.out.print(question);
        while (!scanner.hasNextDouble()) {
            if (!scanner.hasNext()) throw new IllegalArgumentException("No more input.");
            scanner.next();
            System.out.print("Please enter a number. " + question);
        }
        return scanner.nextDouble();
    }
}
