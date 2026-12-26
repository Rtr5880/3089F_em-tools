/**
 * Circuit board track above a ground plane.
 *
 * Z0 and the effective permittivity use the formulas in Ulaby section 2-5. Those assume no losses, so R' and G'
 * come from the usual approximations for conductor and dielectric loss (Pozar section 3.8).
 */
public class Microstrip extends TxLineCalculator {
    private final double w;                    // Track width (m)
    private final double fill;                 // Share of the field inside the substrate (0.5 to 1)
    private final double effectivePermittivity;
    private final double losslessImpedance;    // Ω

    public Microstrip(Materials materials, double w, double h) {
        super(materials);
        requirePositive(w, "track width");
        requirePositive(h, "substrate height");
        if (materials.muR != 1) {
            throw new IllegalArgumentException("The microstrip formulas only work when the relative permeability is 1.");
        }
        this.w = w;
        double s = w / h;
        this.fill = fillFactor(materials.epsilonR, s);
        this.effectivePermittivity = 1 + (materials.epsilonR - 1) * fill;
        double t = Math.pow(30.67 / s, 0.75);
        this.losslessImpedance = 60 / Math.sqrt(effectivePermittivity)
            * Math.log((6 + (2 * Math.PI - 6) * Math.exp(-t)) / s + Math.sqrt(1 + 4 / (s * s)));
    }

    private static double fillFactor(double er, double s) {
        double x = 0.56 * Math.pow((er - 0.9) / (er + 3), 0.05);
        double y = 1 + 0.02 * Math.log((Math.pow(s, 4) + 3.7e-4 * s * s) / (Math.pow(s, 4) + 0.43))
            + 0.05 * Math.log(1 + 1.7e-4 * Math.pow(s, 3));
        return (1 + Math.pow(1 + 10 / s, -x * y)) / 2;
    }

    public double getEffectivePermittivity() { return effectivePermittivity; }

    @Override
    public double getResistancePerUnitLength(double f) {
        return 2 * getSurfaceResistance(f) / w;
    }

    @Override
    public double getInductancePerUnitLength() {
        return losslessImpedance * losslessImpedance * getCapacitancePerUnitLength();
    }

    @Override
    public double getConductancePerUnitLength() {
        return getSigma() * fill / (losslessImpedance * Math.sqrt(effectivePermittivity) * SPEED_OF_LIGHT * EPSILON_0);
    }

    @Override
    public double getCapacitancePerUnitLength() {
        return Math.sqrt(effectivePermittivity) / (losslessImpedance * SPEED_OF_LIGHT);
    }
}
