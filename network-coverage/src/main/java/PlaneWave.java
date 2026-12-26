/** A plane wave: its direction of travel and its E-field. The H-field follows from these two. */
public class PlaneWave {
    public static final double SPEED_OF_LIGHT = 299792458.0;     // m/s
    public static final double MU_0 = 4e-7 * Math.PI;            // H/m
    public static final double ETA_0 = MU_0 * SPEED_OF_LIGHT;    // Free-space impedance, about 376.7 Ω

    private final double[] direction; // Unit vector
    private final ComplexVector eField;
    private final double frequency;   // Hz

    public PlaneWave(double[] direction, ComplexVector eField, double frequency) {
        this.direction = direction;
        this.eField = eField;
        this.frequency = frequency;
    }

    public double[] getDirection() { return direction; }
    public ComplexVector getEField() { return eField; }
    public double getFrequency() { return frequency; }

    /** H = (k x E) / η */
    public ComplexVector getHField() {
        return eField.crossedBy(direction).scale(1 / ETA_0);
    }

    public EMField toField() { return new EMField(eField, getHField()); }

    /** The same wave after travelling some distance, with a real loss factor and a phase delay. */
    public PlaneWave propagate(double amplitudeFactor, double phaseRad) {
        return new PlaneWave(direction, eField.multiply(Phasor.fromMagnitudePhase(amplitudeFactor, phaseRad)), frequency);
    }

    /**
     * Reflects the wave off the ground. The E-field is split into a part perpendicular to the plane of
     * incidence (y) and a part parallel to it, because each has its own reflection coefficient.
     */
    public PlaneWave reflect(double[] normal, double soilSigma, double soilEpsilonR, double soilMuR) {
        double cosIncidence = Math.abs(dot(direction, normal));
        double incidence = Math.acos(Math.min(1, cosIncidence));
        Phasor perpendicular = ReflectionUtils.reflectionCoefficient(
            frequency, false, soilSigma, soilEpsilonR, soilMuR, incidence);
        Phasor parallel = ReflectionUtils.reflectionCoefficient(
            frequency, true, soilSigma, soilEpsilonR, soilMuR, incidence);

        ComplexVector inPlane = new ComplexVector(eField.x, Phasor.ZERO, eField.z);
        ComplexVector outOfPlane = new ComplexVector(Phasor.ZERO, eField.y, Phasor.ZERO);
        // Mirroring keeps the part along the surface and flips the part along the normal
        ComplexVector mirrored = inPlane.add(ComplexVector.of(normal, inPlane.dot(normal).scale(-2)));

        double along = 2 * dot(direction, normal);
        double[] reflectedDirection = {
            direction[0] - along * normal[0], direction[1] - along * normal[1], direction[2] - along * normal[2]
        };
        return new PlaneWave(reflectedDirection,
            mirrored.multiply(parallel).add(outOfPlane.multiply(perpendicular)), frequency);
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}
