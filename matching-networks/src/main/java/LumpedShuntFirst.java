import org.apache.commons.math3.complex.Complex;

/** L-section with the shunt element next to the load, then a series element. */
public class LumpedShuntFirst extends LumpedNetwork {

    public LumpedShuntFirst(double Z0, Complex ZL, double f0) {
        super(Z0, ZL, f0);
        if (!alreadyMatched()) calculate();
    }

    @Override
    public String getName() { return "Lumped Shunt First"; }

    private void calculate() {
        double RL = ZL.getReal(), XL = ZL.getImaginary();
        double magnitudeSquared = RL * RL + XL * XL;
        double sqrtArgument = magnitudeSquared - Z0 * RL;
        if (sqrtArgument < 0) {
            message = "This network only works when RL² + XL² is at least Z0 x RL. Use Lumped Series First instead.";
            return;
        }
        double root = Math.sqrt(RL / Z0) * Math.sqrt(sqrtArgument);
        double B1 = (XL + root) / magnitudeSquared;
        double B2 = (XL - root) / magnitudeSquared;
        addSolution(1, (Z0 / RL) * (B1 * magnitudeSquared - XL), B1);
        if (root > TOLERANCE * Z0) addSolution(2, (Z0 / RL) * (B2 * magnitudeSquared - XL), B2);
    }

    @Override
    protected Complex combine(double seriesX, double shuntB) {
        return ZL.reciprocal().add(new Complex(0, shuntB)).reciprocal().add(new Complex(0, seriesX));
    }
}
