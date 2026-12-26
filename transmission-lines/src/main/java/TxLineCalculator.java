import org.apache.commons.math3.complex.Complex;

/**
 * A transmission line described by the lumped element model (Ulaby chapter 2).
 * Each type of line supplies R', L', G' and C'. Everything else follows from those four.
 */
public abstract class TxLineCalculator {
    public static final double SPEED_OF_LIGHT = 299792458.0;                          // m/s
    public static final double MU_0 = 4e-7 * Math.PI;                                 // H/m
    public static final double EPSILON_0 = 1 / (MU_0 * SPEED_OF_LIGHT * SPEED_OF_LIGHT); // F/m

    private final Materials materials;

    protected TxLineCalculator(Materials materials) {
        this.materials = materials;
    }

    protected static void requirePositive(double value, String name) {
        if (!(value > 0)) throw new IllegalArgumentException("The " + name + " must be greater than 0.");
    }

    public Materials getMaterials() { return materials; }
    protected double getMu() { return materials.muR * MU_0; }
    protected double getEpsilon() { return materials.epsilonR * EPSILON_0; }
    protected double getSigma() { return materials.sigma; }

    /** Surface resistance of the conductors: Rs = sqrt(π f μc / σc) */
    public double getSurfaceResistance(double f) {
        return Math.sqrt(Math.PI * f * MU_0 / materials.sigmaC);
    }

    public abstract double getResistancePerUnitLength(double f);  // R' (Ω/m)
    public abstract double getInductancePerUnitLength();          // L' (H/m)
    public abstract double getConductancePerUnitLength();         // G' (S/m)
    public abstract double getCapacitancePerUnitLength();         // C' (F/m)

    private Complex seriesImpedance(double f) {
        return new Complex(getResistancePerUnitLength(f), 2 * Math.PI * f * getInductancePerUnitLength());
    }

    private Complex shuntAdmittance(double f) {
        return new Complex(getConductancePerUnitLength(), 2 * Math.PI * f * getCapacitancePerUnitLength());
    }

    /** γ = α + jβ = sqrt((R' + jωL')(G' + jωC')) */
    public Complex getPropagationConstant(double f) {
        return seriesImpedance(f).multiply(shuntAdmittance(f)).sqrt();
    }

    /** Z0 = sqrt((R' + jωL') / (G' + jωC')) */
    public Complex getCharacteristicImpedance(double f) {
        return seriesImpedance(f).divide(shuntAdmittance(f)).sqrt();
    }

    /** up = ω / β */
    public double getPhaseVelocity(double f) {
        return 2 * Math.PI * f / getPropagationConstant(f).getImaginary();
    }

    /** λ = 2π / β */
    public double getWavelength(double f) {
        return 2 * Math.PI / getPropagationConstant(f).getImaginary();
    }

    /** Γ = (ZL - Z0) / (ZL + Z0), or 1 for an open circuit. */
    public Complex getReflectionCoefficient(Load load, double f) {
        if (load.isOpen()) return Complex.ONE;
        Complex zl = load.impedanceAt(f), z0 = getCharacteristicImpedance(f);
        return zl.subtract(z0).divide(zl.add(z0));
    }

    /** VSWR = (1 + |Γ|) / (1 - |Γ|). Infinite when everything is reflected. */
    public double getVSWR(Load load, double f) {
        double magnitude = getReflectionCoefficient(load, f).abs();
        return magnitude > 1 - 1e-9 ? Double.POSITIVE_INFINITY : (1 + magnitude) / (1 - magnitude);
    }

    /**
     * Input impedance of a line of the given length (m). This is the same as
     * Z0 (ZL + Z0 tanh γl) / (Z0 + ZL tanh γl), written with Γ so that it also works for an open circuit.
     * It includes losses. Returns infinity where the line looks like an open circuit.
     */
    public Complex getInputImpedance(Load load, double length, double f) {
        Complex reflected = getReflectionCoefficient(load, f)
            .multiply(getPropagationConstant(f).multiply(-2 * length).exp());
        Complex denominator = Complex.ONE.subtract(reflected);
        if (denominator.abs() < 1e-12) return Complex.INF;
        return getCharacteristicImpedance(f).multiply(Complex.ONE.add(reflected)).divide(denominator);
    }

    /** Forward voltage phasor at z (the load is at z = 0, the generator at z = -length), for a 1 V wave at the load. */
    public Complex getForwardVoltage(double z, double f) {
        return getPropagationConstant(f).multiply(-z).exp();
    }

    /** Reflected voltage phasor at z. */
    public Complex getReflectedVoltage(Load load, double z, double f) {
        return getReflectionCoefficient(load, f).multiply(getPropagationConstant(f).multiply(z).exp());
    }

    /** Total voltage phasor at z. */
    public Complex getVoltage(Load load, double z, double f) {
        return getForwardVoltage(z, f).add(getReflectedVoltage(load, z, f));
    }

    /** Total current phasor at z. The reflected current has the opposite sign to the reflected voltage. */
    public Complex getCurrent(Load load, double z, double f) {
        return getForwardVoltage(z, f).subtract(getReflectedVoltage(load, z, f)).divide(getCharacteristicImpedance(f));
    }
}
