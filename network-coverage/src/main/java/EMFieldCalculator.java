import java.util.List;
import java.util.Locale;

/** Calculates the fields at the receiver from the direct wave and every reflected wave. */
public class EMFieldCalculator {

    public static FieldResults calculate(SimulationParameters p, RadiationPattern pattern, Geometry geometry) {
        double txX = geometry.getAntennaX(), txZ = geometry.getAntennaZ();
        double rxX = p.getRxX(), rxZ = p.getRxZ();
        if (txZ <= geometry.interpolateZ(txX)) throw new IllegalArgumentException("The transmitter is below the ground.");
        if (rxZ <= geometry.interpolateZ(rxX)) {
            throw new IllegalArgumentException(String.format(Locale.US,
                "The receiver is below the ground, which is at z = %.2f m there.", geometry.interpolateZ(rxX)));
        }
        if (Math.hypot(rxX - txX, rxZ - txZ) < 1e-6) {
            throw new IllegalArgumentException("The receiver can't be in the same place as the transmitter.");
        }

        FieldResults results = new FieldResults(p.getFrequency());
        if (!geometry.isBlocked(txX, txZ, rxX, rxZ)) {
            RayPath direct = new RayPath(
                List.of(new double[] {txX, txZ}, new double[] {rxX, rxZ}), List.of());
            results.setDirect(direct, wave(p, pattern, geometry, direct, true), wave(p, pattern, geometry, direct, false));
        }
        for (RayPath path : geometry.findReflectionPaths(txX, txZ, rxX, rxZ, p.getMaxBounces())) {
            results.addReflection(path, wave(p, pattern, geometry, path, true), wave(p, pattern, geometry, path, false));
        }
        return results;
    }

    /** The field at the receiver from one path and one polarisation. */
    static EMField wave(SimulationParameters p, RadiationPattern pattern, Geometry geometry,
                        RayPath path, boolean vPol) {
        double[] k = path.getLaunchDirection();
        double power = vPol ? p.getTxPowerV() : p.getTxPowerH();
        double phase = vPol ? 0 : p.getPhaseShiftH();

        // Power density: S = P D F / (4π R²) = |E|² / (2 η), so this is the peak E-field at 1 m
        double eAtOneMetre = Math.sqrt(2 * PlaneWave.ETA_0 * power * pattern.getDirectivity()
            * pattern.valueTowards(k[0], k[2]) / (4 * Math.PI));

        // H pol points along y. V pol is in the x-z plane, at right angles to the wave, and points upwards.
        double[] polarisation = vPol
            ? new double[] {k[0] >= 0 ? -k[2] : k[2], 0, Math.abs(k[0])}
            : new double[] {0, 1, 0};

        PlaneWave wave = new PlaneWave(k,
            ComplexVector.of(polarisation, Phasor.fromMagnitudePhase(eAtOneMetre, phase)), p.getFrequency());
        for (double[] normal : path.getNormals()) {
            wave = wave.reflect(normal, geometry.getSoilSigma(), geometry.getSoilEpsilonR(), geometry.getSoilMuR());
        }
        // The wave keeps spreading out after it reflects, so the whole path length sets the loss and phase
        double wavenumber = 2 * Math.PI * p.getFrequency() / PlaneWave.SPEED_OF_LIGHT;
        return wave.propagate(1 / path.getLength(), -wavenumber * path.getLength()).toField();
    }

    /** Time domain form of a phasor: |A| cos(2πft + φ). */
    public static String toTimeDomain(Phasor phasor, double frequencyHz) {
        return String.format(Locale.US, "%.3e cos(2π × %.4e t %s %.4f)",
            phasor.getMagnitude(), frequencyHz, phasor.getPhaseRad() < 0 ? "-" : "+", Math.abs(phasor.getPhaseRad()));
    }
}
