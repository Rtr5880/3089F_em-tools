import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Console version. Run with an antenna file and a geometry file as arguments. */
public class Main {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        if (args.length != 2) {
            System.out.println("Usage: Main <antenna file.nri> <geometry file.geo>");
            return;
        }
        try {
            RadiationPattern pattern = FileReaderUtils.readRadiationPattern(args[0]);
            Geometry geometry = FileReaderUtils.readGeometry(args[1]);
            SimulationParameters parameters = InputUtils.readUserInputs(pattern.getFrequency());
            System.out.println("\n" + EMFieldCalculator.calculate(parameters, pattern, geometry).toReport());
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
