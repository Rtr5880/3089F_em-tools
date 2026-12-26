import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        // === 1. Read antenna pattern and geometry files ===
        String nriFile = "EEE3089F Antenna Pattern Demo.nri";
        String geoFile = "EEE3089F Geometry Demo.geo";
        RadiationPattern pattern = FileReaderUtils.readRadiationPattern(nriFile);
        Geometry geometry = FileReaderUtils.readGeometry(geoFile);

        // === 2. Verify file reading ===
        System.out.println("=== File Data Verification ===");
        System.out.println("Antenna Position: (" + geometry.getAntennaX() + ", " + geometry.getAntennaZ() + ")");
        System.out.println("Soil Properties: σ=" + geometry.getSoilSigma() + ", ε_r=" + geometry.getSoilEpsilonR() + "μ_r=" + geometry.getSoilMuR());
        System.out.println("Radiation Pattern Frequency: " + pattern.getFrequency() / 1e9 + " GHz");
        System.out.println("Directivity: " + pattern.getDirectivity());

        // === 3. Get user inputs ===
        SimulationParameters params = InputUtils.readUserInputs();

        // === 4. Calculate reflection points (multi-bounce paths) ===
        List<ReflectionPoint> reflectionPoints = geometry.findAllReflectionPoints(
            geometry.getAntennaX(),
            -geometry.getAntennaZ(),  // image transmitter Z
            params.getRxX(),
            params.getRxZ(),
            params.getMaxBounces()
        );

        // === 5. Convert to PlotUtils multi-bounce path format ===
        List<List<double[]>> reflPathsList = new ArrayList<>();
        for (ReflectionPoint rp : reflectionPoints) {
            List<double[]> path = new ArrayList<>();
            // Start at the first reflection point
            path.add(new double[]{rp.getFirstX(), rp.getFirstZ()});
            // If multi-bounce reflection, add intermediate points here
            if (rp.getIntermediatePoints() != null) {
                for (double[] inter : rp.getIntermediatePoints()) {
                    path.add(inter);
                }
            }
            // End at last reflection point
            path.add(new double[]{rp.getLastX(), rp.getLastZ()});
            reflPathsList.add(path);
        }

        // === 6. Calculate all field components ===
        List<EMField> allFields = EMFieldCalculator.calculateAllFieldComponents(
            params.getTxPowerV(),
            params.getTxPowerH(),
            params.getPhaseShiftH(),
            pattern,
            geometry,
            geometry.getAntennaX(),
            geometry.getAntennaZ(),
            params.getRxX(),
            params.getRxZ(),
            params.getMaxBounces()
        );

        // === 7. Display individual field components ===
        System.out.println("\n=== Field Components ===");
        String[] labels = {
            "Direct V-pol", "Direct H-pol",
            "Total Reflected V-pol", "Total Reflected H-pol"
        };
        for (int i = 0; i < allFields.size(); i++) {
            EMField field = allFields.get(i);
            System.out.printf("%s E: %s | H: %s%n",
                labels[i],
                field.getEField().toString(),
                field.getHField().toString());
        }

        // === 8. Calculate and display total field ===
        EMField total = EMFieldCalculator.calculateTotalField(allFields);
        System.out.println("\n=== Total Field ===");
        System.out.println("E: " + total.getEField().toString());
        System.out.println("H: " + total.getHField().toString());

        // === 9. Time-domain expression ===
        System.out.println("\n=== Time-Domain ===");
        String timeExpr = EMFieldCalculator.phasorToTimeDomain(
            total.getEField(),
            pattern.getFrequency()
        );
        System.out.println("E(t): " + timeExpr);

        // === 10. Visualizations ===
        PlotUtils.plotAntennaPattern(pattern);

        PlotUtils.plotGroundProfileWithPaths(
            geometry,
            geometry.getAntennaX(), geometry.getAntennaZ(),
            params.getRxX(), params.getRxZ(),
            reflPathsList
        );

        // Keep application running until plots are closed
        System.out.println("\nClose charts to exit application...");
    }
}
