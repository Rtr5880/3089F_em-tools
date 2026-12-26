/** Coaxial line. */
public class Coaxial extends TxLineCalculator {
    private final double a; // Radius of the inner conductor (m)
    private final double b; // Inside radius of the outer conductor (m)

    public Coaxial(Materials materials, double a, double b) {
        super(materials);
        requirePositive(a, "inner radius");
        if (!(b > a)) throw new IllegalArgumentException("The outer radius must be larger than the inner radius.");
        this.a = a;
        this.b = b;
    }

    @Override
    public double getResistancePerUnitLength(double f) {
        return getSurfaceResistance(f) / (2 * Math.PI) * (1 / a + 1 / b);
    }

    @Override
    public double getInductancePerUnitLength() {
        return getMu() / (2 * Math.PI) * Math.log(b / a);
    }

    @Override
    public double getConductancePerUnitLength() {
        return 2 * Math.PI * getSigma() / Math.log(b / a);
    }

    @Override
    public double getCapacitancePerUnitLength() {
        return 2 * Math.PI * getEpsilon() / Math.log(b / a);
    }
}
