import org.apache.commons.math3.complex.Complex;

/** L-section with the series element next to the load, then a shunt element. Needs RL <= Z0. */
public class LumpedSeriesFirst extends LumpedNetwork {

    public LumpedSeriesFirst(double Z0, Complex ZL, double f0) {
        super(Z0, ZL, f0);
        if (!alreadyMatched()) calculate();
    }

    @Override
    public String getName() { return "Lumped Series First"; }

    private void calculate() {
        double RL = ZL.getReal(), XL = ZL.getImaginary();
        if (RL > Z0) {
            message = "This network only works when RL is less than or equal to Z0. Use Lumped Shunt First instead.";
            return;
        }
        double sqrtX = Math.sqrt(RL * (Z0 - RL));
        double sqrtB = Math.sqrt((Z0 - RL) / RL) / Z0;
        addSolution(1, sqrtX - XL, sqrtB);
        if (sqrtX > TOLERANCE * Z0) addSolution(2, -sqrtX - XL, -sqrtB);
    }

    @Override
    protected Complex combine(double seriesX, double shuntB) {
        Complex loadBranch = ZL.add(new Complex(0, seriesX));
        return loadBranch.reciprocal().add(new Complex(0, shuntB)).reciprocal();
    }
}
