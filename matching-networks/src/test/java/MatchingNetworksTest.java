import static org.junit.Assert.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;

public class MatchingNetworksTest {

    private static double[] loads() { return new double[] {5, 20, 50, 75, 100, 300}; }
    private static double[] reactances() { return new double[] {-150, -20, 0, 30, 200}; }

    @Test
    public void everySolutionMatchesAtTheDesignFrequency() {
        for (double rl : loads()) for (double xl : reactances()) {
            Complex zl = new Complex(rl, xl);
            List<MatchingNetwork> networks = new ArrayList<>(List.of(
                new LumpedShuntFirst(50, zl, 1e9), new LumpedSeriesFirst(50, zl, 1e9),
                new SingleStub(50, zl, 1e9), new SingleStubMicrostrip(50, zl, 1e9, 4.4, 1.6e-3)));
            if (xl == 0) {
                networks.add(new QuarterWaveTransformer(50, zl, 1e9));
                networks.add(new QuarterWaveTransformerMicrostrip(50, zl, 1e9, 4.4, 1.6e-3));
            }
            for (MatchingNetwork n : networks) for (MatchingSolution s : n.getSolutions()) {
                assertEquals(s.getName() + " for " + zl, 1, s.swr(1e9), 1e-6);
            }
        }
    }

    @Test
    public void lumpedNetworkMatchesPozarExample51() { // ZL = 200 - j100, Z0 = 100, 500 MHz
        List<MatchingSolution> s = new LumpedShuntFirst(100, new Complex(200, -100), 500e6).getSolutions();
        assertArrayEquals(new String[] {"L = 38.98 nH", "C = 922.8 fF"}, s.get(0).getLabels());
        assertArrayEquals(new String[] {"C = 2.599 pF", "L = 46.14 nH"}, s.get(1).getLabels());
    }

    @Test
    public void singleStubMatchesPozarExample52() { // ZL = 60 - j80, Z0 = 50
        List<String> lines = new ArrayList<>();
        for (MatchingSolution s : new SingleStub(50, new Complex(60, -80), 2e9).getSolutions()) {
            if (s.getLabels()[2].equals("short")) lines.add(s.getLabels()[0] + ", " + s.getLabels()[1]);
        }
        assertTrue(lines.toString(), lines.contains("d = 0.11042 λ, l = 0.09497 λ"));
        assertTrue(lines.toString(), lines.contains("d = 0.25944 λ, l = 0.40503 λ"));
    }

    @Test
    public void quarterWaveImpedance() {
        assertEquals("Z1 = 70.71 Ω", new QuarterWaveTransformer(50, new Complex(100, 0), 1e9).getSolutions().get(0).getLabels()[0]);
        assertTrue(new QuarterWaveTransformer(50, new Complex(100, 5), 1e9).getSolutions().isEmpty());
    }

    @Test
    public void capacitorsAndInductorsChangeDifferentlyWithFrequency() {
        // Second solution: series C = 2.599 pF and shunt L = 46.14 nH. Checked by hand at 600 MHz.
        MatchingSolution s = new LumpedShuntFirst(100, new Complex(200, -100), 500e6).getSolutions().get(1);
        double w = 2 * Math.PI * 600e6;
        Complex shunt = new Complex(0, w * 46.139e-9);
        Complex expected = new Complex(200, -100).reciprocal().add(shunt.reciprocal()).reciprocal()
            .add(new Complex(0, -1 / (w * 2.5990e-12)));
        assertEquals(expected.getReal(), s.inputImpedance(600e6).getReal(), 0.05);
        assertEquals(expected.getImaginary(), s.inputImpedance(600e6).getImaginary(), 0.05);
    }

    @Test
    public void microstripMatchesTextbook() { // 50 Ω on εr = 2.2 needs W/h of about 3.08 (Pozar example 3.7)
        assertEquals(3.081, Microstrip.width(50, 2.2, 1), 0.03);
        assertEquals(1.87, Microstrip.effectivePermittivity(3.081, 2.2), 0.01);
    }

    @Test
    public void wizardPicksASuitableNetworkForEachCase() {
        MatchingWizard.Goal goal = MatchingWizard.Goal.BALANCED;
        // Low frequency: transmission lines would be far too long
        assertTrue(new MatchingWizard(50, new Complex(20, 30), 50e6, null, null, goal).getBest().getName().startsWith("Lumped"));
        // High frequency, real load
        assertTrue(new MatchingWizard(50, new Complex(100, 0), 3e9, 4.4, 1.6e-3, goal).getBest().getName().contains("Quarter Wave"));
        // High frequency, complex load
        assertTrue(new MatchingWizard(50, new Complex(60, -80), 3e9, 4.4, 1.6e-3, goal).getBest().getName().contains("Single Stub"));
    }

    @Test
    public void matchedLoadNeedsNoNetwork() {
        assertNull(new MatchingWizard(50, new Complex(50, 0), 1e9, null, null, MatchingWizard.Goal.BALANCED).getBest());
    }

    @Test(expected = IllegalArgumentException.class)
    public void loadWithoutResistanceIsRejected() {
        new SingleStub(50, new Complex(0, 30), 1e9);
    }
}
