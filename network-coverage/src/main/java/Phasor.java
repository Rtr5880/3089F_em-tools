import java.util.Locale;

/** An immutable complex number. Phases are always in radians. */
public class Phasor {
    public static final Phasor ZERO = new Phasor(0, 0);

    private final double real;
    private final double imag;

    public Phasor(double real, double imag) {
        this.real = real;
        this.imag = imag;
    }

    public static Phasor fromMagnitudePhase(double magnitude, double phaseRad) {
        return new Phasor(magnitude * Math.cos(phaseRad), magnitude * Math.sin(phaseRad));
    }

    public Phasor add(Phasor other) {
        return new Phasor(real + other.real, imag + other.imag);
    }

    public Phasor minus(Phasor other) {
        return new Phasor(real - other.real, imag - other.imag);
    }

    public Phasor scale(double factor) {
        return new Phasor(real * factor, imag * factor);
    }

    public Phasor multiply(Phasor other) {
        return new Phasor(real * other.real - imag * other.imag, real * other.imag + imag * other.real);
    }

    public Phasor divide(Phasor other) {
        double denominator = other.real * other.real + other.imag * other.imag;
        return new Phasor(
            (real * other.real + imag * other.imag) / denominator,
            (imag * other.real - real * other.imag) / denominator
        );
    }

    /** Principal square root (the one with a real part that isn't negative). */
    public Phasor sqrt() {
        return fromMagnitudePhase(Math.sqrt(getMagnitude()), getPhaseRad() / 2);
    }

    public double getReal() { return real; }
    public double getImag() { return imag; }
    public double getMagnitude() { return Math.hypot(real, imag); }
    public double getPhaseRad() { return Math.atan2(imag, real); }

    /** Polar form with the phase in degrees. Has no unit, because it is used for both E and H. */
    @Override
    public String toString() {
        return String.format(Locale.US, "%.3e ∠ %7.2f°", getMagnitude(),
            getMagnitude() == 0 ? 0 : Math.toDegrees(getPhaseRad()));
    }
}
