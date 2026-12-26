/** Two parallel round wires. */
public class TwoWire extends TxLineCalculator {
    private final double d; // Diameter of each wire (m)
    private final double shape; // ln(D/d + sqrt((D/d)² - 1)), where D is the distance between centres

    public TwoWire(Materials materials, double d, double D) {
        super(materials);
        requirePositive(d, "wire diameter");
        if (!(D > d)) {
            throw new IllegalArgumentException("The distance between centres must be larger than the wire diameter, or the wires touch.");
        }
        this.d = d;
        double ratio = D / d;
        this.shape = Math.log(ratio + Math.sqrt(ratio * ratio - 1));
    }

    @Override
    public double getResistancePerUnitLength(double f) {
        return 2 * getSurfaceResistance(f) / (Math.PI * d);
    }

    @Override
    public double getInductancePerUnitLength() {
        return getMu() / Math.PI * shape;
    }

    @Override
    public double getConductancePerUnitLength() {
        return Math.PI * getSigma() / shape;
    }

    @Override
    public double getCapacitancePerUnitLength() {
        return Math.PI * getEpsilon() / shape;
    }
}
