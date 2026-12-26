import java.util.List;

public class InterpolationTest {
    public static void main(String[] args) {
        // Test 1: Radiation Pattern Interpolation (V-pol example)
        RadiationPattern pattern = new RadiationPattern();
        pattern.addDataPoint(0.0, 1.0, true);    // V-pol
        pattern.addDataPoint(30.0, 2.0, true);
        pattern.addDataPoint(60.0, 3.0, true);
        pattern.addDataPoint(90.0, 4.0, true);

        // Interpolate at theta=45° for V-pol (should be between 30 and 60)
        List<Double> thetaList = pattern.getThetaVPol();
        List<Double> fList = pattern.getFVPol();
        double interpolatedF = InterpolationUtils.linearInterpolation(thetaList, fList, 45.0);
        System.out.println("Interpolated F (V-pol) at theta=45°: " + interpolatedF);
        // Expected: 2.0 + (3.0 - 2.0) * (45 - 30)/(60 - 30) = 2.5
        System.out.println("Expected: 2.5");

        // Optional: Test H-pol separately (example)
        pattern.addDataPoint(0.0, 0.5, false);    // H-pol
        pattern.addDataPoint(30.0, 1.0, false);
        pattern.addDataPoint(60.0, 1.5, false);
        pattern.addDataPoint(90.0, 2.0, false);

        List<Double> thetaListH = pattern.getThetaHPol();
        List<Double> fListH = pattern.getFHPol();
        double interpolatedFH = InterpolationUtils.linearInterpolation(thetaListH, fListH, 45.0);
        System.out.println("Interpolated F (H-pol) at theta=45°: " + interpolatedFH);
        // Expected: 1.0 + (1.5 - 1.0) * (45 - 30)/(60 - 30) = 1.25
        System.out.println("Expected: 1.25");

        // Test 2: Ground Geometry Interpolation
        Geometry geometry = new Geometry();
        geometry.addPoint(0.0, 0.0);
        geometry.addPoint(50.0, 10.0);
        geometry.addPoint(100.0, 20.0);

        // Interpolate z at x=75 (should be between 50 and 100)
        List<Double> xList = geometry.getXList();
        List<Double> zList = geometry.getZList();
        double interpolatedZ = InterpolationUtils.linearInterpolation(xList, zList, 75.0);
        System.out.println("Interpolated ground z at x=75: " + interpolatedZ);
        // Expected: 10.0 + (20.0 - 10.0) * (75 - 50)/(100 - 50) = 15.0
        System.out.println("Expected: 15.0");
    }
}
