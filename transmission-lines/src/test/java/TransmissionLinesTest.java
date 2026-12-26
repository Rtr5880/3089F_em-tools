import static org.junit.Assert.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.Test;

public class TransmissionLinesTest {
    private static final Materials AIR = new Materials(Materials.COPPER, 1, 1, 0);
    private static final Materials NO_LOSS = new Materials(1e30, 1, 1, 0);

    private static void assertClose(Complex expected, Complex actual, double tolerance) {
        assertEquals(0, expected.subtract(actual).abs(), tolerance);
    }

    @Test
    public void coaxialMatchesTextbook() { // Air-filled copper line, diameters 0.6 cm and 1.2 cm, 1 MHz
        Coaxial line = new Coaxial(AIR, 3e-3, 6e-3);
        assertEquals(2.08e-2, line.getResistancePerUnitLength(1e6), 1e-4);
        assertEquals(0.139e-6, line.getInductancePerUnitLength(), 1e-9);
        assertEquals(0, line.getConductancePerUnitLength(), 0);
        assertEquals(80.3e-12, line.getCapacitancePerUnitLength(), 0.1e-12);
    }

    @Test
    public void twoWireMatchesTextbook() { // Wires of 1 mm radius, 2 cm apart, in air
        TwoWire line = new TwoWire(AIR, 2e-3, 20e-3);
        assertEquals(1.20e-6, line.getInductancePerUnitLength(), 0.01e-6);
        assertEquals(9.29e-12, line.getCapacitancePerUnitLength(), 0.01e-12);
    }

    @Test
    public void parallelPlateFormulas() {
        ParallelPlate line = new ParallelPlate(new Materials(Materials.COPPER, 2, 1, 1e-3), 10e-3, 1e-3);
        assertEquals(TxLineCalculator.MU_0 / 10, line.getInductancePerUnitLength(), 1e-15);
        assertEquals(20 * TxLineCalculator.EPSILON_0, line.getCapacitancePerUnitLength(), 1e-20);
        assertEquals(1e-2, line.getConductancePerUnitLength(), 1e-12);
        assertEquals(200 * line.getSurfaceResistance(1e9), line.getResistancePerUnitLength(1e9), 1e-9);
    }

    @Test
    public void microstripMatchesTextbook() { // A 50 Ω track on sapphire (εr = 9) has w/h of 1.056
        Microstrip line = new Microstrip(new Materials(1e30, 9, 1, 0), 1.056 * 0.5e-3, 0.5e-3);
        assertEquals(50, line.getCharacteristicImpedance(10e9).getReal(), 0.1);
        assertEquals(6.11, line.getEffectivePermittivity(), 0.01);
    }

    @Test
    public void wavesInAirTravelAtTheSpeedOfLight() {
        TxLineCalculator line = new Coaxial(NO_LOSS, 1e-3, 3e-3);
        assertEquals(TxLineCalculator.SPEED_OF_LIGHT, line.getPhaseVelocity(1e9), 1);
        assertEquals(TxLineCalculator.SPEED_OF_LIGHT / 1e9, line.getWavelength(1e9), 1e-9);
    }

    @Test
    public void inputImpedanceOfSpecialLengths() {
        TxLineCalculator line = new Coaxial(NO_LOSS, 1e-3, 3e-3);
        double f = 1e9, wavelength = line.getWavelength(f), z0 = line.getCharacteristicImpedance(f).getReal();
        Load load = Load.fixed(100, 30);
        // Half a wavelength repeats the load, and a quarter wavelength inverts it
        assertClose(new Complex(100, 30), line.getInputImpedance(load, wavelength / 2, f), 1e-6);
        assertClose(new Complex(100, 30).reciprocal().multiply(z0 * z0), line.getInputImpedance(load, wavelength / 4, f), 1e-6);
        // At an eighth of a wavelength, a short looks like +jZ0 and an open looks like -jZ0
        assertClose(new Complex(0, z0), line.getInputImpedance(Load.shortCircuit(), wavelength / 8, f), 1e-6);
        assertClose(new Complex(0, -z0), line.getInputImpedance(Load.openCircuit(), wavelength / 8, f), 1e-6);
    }

    @Test
    public void shortAndOpenCircuitsReflectEverything() {
        TxLineCalculator line = new Coaxial(AIR, 1e-3, 3e-3);
        assertClose(new Complex(-1, 0), line.getReflectionCoefficient(Load.shortCircuit(), 1e9), 1e-12);
        assertClose(new Complex(1, 0), line.getReflectionCoefficient(Load.openCircuit(), 1e9), 1e-12);
        assertEquals(Double.POSITIVE_INFINITY, line.getVSWR(Load.shortCircuit(), 1e9), 0);
        assertEquals(Double.POSITIVE_INFINITY, line.getVSWR(Load.openCircuit(), 1e9), 0);
    }

    @Test
    public void longLossyLineLooksLikeItsOwnImpedance() {
        TxLineCalculator line = new Coaxial(new Materials(Materials.COPPER, 2, 1, 1e-3), 1e-3, 3e-3);
        assertClose(line.getCharacteristicImpedance(1e9), line.getInputImpedance(Load.shortCircuit(), 500, 1e9), 1e-6);
    }

    @Test
    public void voltageOverCurrentIsTheInputImpedance() {
        TxLineCalculator line = new Coaxial(new Materials(Materials.COPPER, 2, 1, 1e-4), 1e-3, 3e-3);
        Load load = new Load(Load.Type.PARALLEL_RC, 80, 2e-12);
        Complex ratio = line.getVoltage(load, -0.37, 1e9).divide(line.getCurrent(load, -0.37, 1e9));
        assertClose(line.getInputImpedance(load, 0.37, 1e9), ratio, 1e-9);
    }

    @Test
    public void loadsChangeWithFrequency() {
        double w = 2 * Math.PI * 2e9;
        assertClose(new Complex(50, w * 5e-9), new Load(Load.Type.SERIES_RL, 50, 5e-9).impedanceAt(2e9), 1e-9);
        assertClose(new Complex(50, -1 / (w * 2e-12)), new Load(Load.Type.SERIES_RC, 50, 2e-12).impedanceAt(2e9), 1e-9);
    }

    @Test
    public void impossibleShapesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Coaxial(AIR, 3e-3, 2e-3));
        assertThrows(IllegalArgumentException.class, () -> new TwoWire(AIR, 3e-3, 2e-3));
        assertThrows(IllegalArgumentException.class, () -> new ParallelPlate(AIR, 0, 2e-3));
        assertThrows(IllegalArgumentException.class, () -> new Materials(5.8e7, 0.5, 1, 0));
    }
}
