/** Two wide, flat conductors. */
public class ParallelPlate extends TxLineCalculator {
    private final double w; // Width of each plate (m)
    private final double h; // Distance between the plates (m)

    public ParallelPlate(Materials materials, double w, double h) {
        super(materials);
        requirePositive(w, "plate width");
        requirePositive(h, "distance between the plates");
        this.w = w;
        this.h = h;
    }

    @Override
    public double getResistancePerUnitLength(double f) {
        return 2 * getSurfaceResistance(f) / w;
    }

    @Override
    public double getInductancePerUnitLength() {
        return getMu() * h / w;
    }

    @Override
    public double getConductancePerUnitLength() {
        return getSigma() * w / h;
    }

    @Override
    public double getCapacitancePerUnitLength() {
        return getEpsilon() * w / h;
    }
}
