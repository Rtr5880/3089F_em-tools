import java.util.Scanner;

public class InputUtils {
    public static SimulationParameters readUserInputs() {
        Scanner scanner = new Scanner(System.in);
        SimulationParameters params = new SimulationParameters();

        System.out.print("Enter Transmit Power for V polarization (W): ");
        params.setTxPowerV(scanner.nextDouble());

        System.out.print("Enter Transmit Power for H polarization (W): ");
        params.setTxPowerH(scanner.nextDouble());

        System.out.print("Enter phase shift of H polarization relative to V (degrees): ");
        params.setPhaseShiftH(Math.toRadians(scanner.nextDouble()));

        System.out.print("Enter X coordinate of receive location (m): ");
        params.setRxX(scanner.nextDouble());

        System.out.print("Enter Z coordinate of receive location (m): ");
        params.setRxZ(scanner.nextDouble());

         System.out.print("Max Reflection Bounces (1-3): ");
         params.setMaxBounces(scanner.nextInt());

        System.out.println("User inputs received successfully!");
        return params;
    }
}