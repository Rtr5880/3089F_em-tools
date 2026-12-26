import static org.junit.Assert.*;
import org.junit.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class NetworkCoverageTest {
    private static final double F = 900e6;

    private static RadiationPattern isotropic() {
        RadiationPattern p = new RadiationPattern();
        p.setFrequency(F);
        p.setDirectivity(1);
        p.addDataPoint(0, 1);
        p.addDataPoint(180, 1);
        return p;
    }

    private static Geometry flat(double groundZ, double antennaHeight, double sigma, double epsilonR) {
        Geometry g = new Geometry();
        g.setAntennaPosition(0, 0, groundZ + antennaHeight);
        g.setSoilProperties(sigma, epsilonR, 1);
        g.addPoint(-100, groundZ);
        g.addPoint(1000, groundZ);
        return g;
    }

    private static SimulationParameters rx(double x, double z) {
        return new SimulationParameters(1, 1, 0, F, x, z, 1);
    }

    @Test
    public void directFieldStrengthAndPhase() {
        FieldResults r = EMFieldCalculator.calculate(rx(100, 20), isotropic(), flat(0, 20, 0, 4));
        Phasor ez = r.getDirectV().getEField().z, ey = r.getDirectH().getEField().y;
        assertEquals(Math.sqrt(60) / 100, ez.getMagnitude(), 1e-4); // About sqrt(60 P D) / R
        double phase = -2 * Math.PI * F / PlaneWave.SPEED_OF_LIGHT * 100;
        assertEquals(0, Math.IEEEremainder(ez.getPhaseRad() - phase, 2 * Math.PI), 1e-6);
        assertEquals(ez.getMagnitude(), ey.getMagnitude(), 1e-12);
        // Travelling in +x: V pol has E along +z, so H is along -y. H pol has E along +y, so H is along +z.
        assertEquals(-1 / PlaneWave.ETA_0, r.getDirectV().getHField().y.divide(ez).getReal(), 1e-9);
        assertEquals(1 / PlaneWave.ETA_0, r.getDirectH().getHField().z.divide(ey).getReal(), 1e-9);
    }

    @Test
    public void hPolPhaseShiftIsInDegrees() {
        Geometry g = flat(0, 20, 0, 4);
        FieldResults a = EMFieldCalculator.calculate(rx(100, 20), isotropic(), g);
        FieldResults b = EMFieldCalculator.calculate(new SimulationParameters(1, 1, 90, F, 100, 20, 1), isotropic(), g);
        Phasor ratio = b.getDirectH().getEField().y.divide(a.getDirectH().getEField().y);
        assertEquals(Math.PI / 2, ratio.getPhaseRad(), 1e-9);
    }

    @Test
    public void reflectionPointDoesNotDependOnGroundLevel() {
        for (double level : new double[] {0, 5, -12}) {
            List<RayPath> paths = flat(level, 20, 0, 4).findReflectionPaths(0, level + 20, 100, level + 10, 1);
            assertEquals(1, paths.size());
            assertEquals(100 * 20 / 30.0, paths.get(0).getPoints().get(1)[0], 1e-9);
            assertEquals(Math.hypot(100, 30), paths.get(0).getLength(), 1e-9);
        }
    }

    @Test
    public void valleyGivesDoubleReflections() {
        Geometry g = new Geometry();
        g.addPoint(-100, 100);
        g.addPoint(0, 0);
        g.addPoint(100, 100);
        // A 90 degree corner always has one double reflection, with total length |tx + rx|
        List<RayPath> paths = g.findReflectionPaths(-10, 50, 20, 60, 2);
        List<double[]> points = paths.get(paths.size() - 1).getPoints();
        assertEquals(4, points.size());
        assertEquals(Math.hypot(10, 110), paths.get(paths.size() - 1).getLength(), 1e-9);
    }

    @Test
    public void groundCanBlockTheDirectPath() {
        Geometry g = new Geometry();
        g.addPoint(0, 0);
        g.addPoint(50, 40);
        g.addPoint(100, 0);
        assertTrue(g.isBlocked(0, 10, 100, 10));
        assertFalse(g.isBlocked(0, 50, 100, 50));
    }

    @Test
    public void reflectionCoefficients() {
        // Straight down onto εr = 4: both are (1 - 2) / (1 + 2)
        assertEquals(-1 / 3.0, ReflectionUtils.reflectionCoefficient(F, true, 0, 4, 1, 0).getReal(), 1e-12);
        assertEquals(-1 / 3.0, ReflectionUtils.reflectionCoefficient(F, false, 0, 4, 1, 0).getReal(), 1e-12);
        // V pol has no reflection at the Brewster angle
        assertEquals(0, ReflectionUtils.reflectionCoefficient(F, true, 0, 4, 1, Math.atan(2)).getMagnitude(), 1e-12);
    }

    @Test
    public void metalGroundCancelsTheHorizontalField() {
        // Just above a near perfect conductor, the total E-field along the surface has to be zero
        FieldResults r = EMFieldCalculator.calculate(rx(100, 1e-6), isotropic(), flat(0, 20, 1e12, 1));
        ComplexVector e = r.getTotal().getEField();
        assertEquals(0, e.x.getMagnitude() / e.z.getMagnitude(), 1e-3);
        assertEquals(0, e.y.getMagnitude() / e.z.getMagnitude(), 1e-3);
    }

    @Test
    public void patternAngleReference() {
        RadiationPattern p = new RadiationPattern();
        for (int t = 0; t <= 180; t += 10) p.addDataPoint(t, Math.pow(Math.sin(Math.toRadians(t)), 2));
        assertEquals(1, p.valueTowards(1, 0), 1e-9);  // Strongest sideways when measured from the z axis
        assertEquals(1, p.valueTowards(-1, 0), 1e-9); // and symmetric
        p.setAngleReference(RadiationPattern.AngleReference.HORIZONTAL);
        assertEquals(0, p.valueTowards(1, 0), 1e-9);
        assertEquals(1, p.valueTowards(0, 1), 1e-9);
    }

    @Test
    public void readsFilesAndReportsProblems() throws IOException {
        Path good = Files.createTempFile("good", ".geo");
        Files.writeString(good, "% comment\nAntenna_x = 1\nAntenna_z = 30 % mast\nsoil_sigma = 0.01\n"
            + "soil_epsilon_r = 15\nsoil_mu_r = 1\nx, z\n0, 2\n10, 4\n");
        Geometry g = FileReaderUtils.readGeometry(good.toString());
        assertEquals(30, g.getAntennaZ(), 0);
        assertEquals(3, g.interpolateZ(5), 1e-12);

        Path bad = Files.createTempFile("bad", ".nri");
        Files.writeString(bad, "f = 1e9\ndirectivity = 2\ntheta, F\n0, -3\n10, 0\n");
        IOException e = assertThrows(IOException.class, () -> FileReaderUtils.readRadiationPattern(bad.toString()));
        assertTrue(e.getMessage(), e.getMessage().contains("line 4"));
    }
}
