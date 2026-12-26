import org.apache.commons.math3.complex.Complex;
import java.util.Locale;

/** Quarter-wave line of impedance sqrt(Z0 RL). Only works for real loads. */
public class QuarterWaveTransformer extends MatchingNetwork {
    protected final double Z1; // Impedance of the quarter-wave section

    public QuarterWaveTransformer(double Z0, Complex ZL, double f0) {
        this(Z0, ZL, f0, RF.SPEED_OF_LIGHT, "");
    }

    /** Used by the microstrip version, where waves travel more slowly than in air. */
    protected QuarterWaveTransformer(double Z0, Complex ZL, double f0, double velocity, String extraDetails) {
        super(Z0, ZL, f0);
        this.Z1 = Math.sqrt(Z0 * ZL.getReal());
        if (alreadyMatched()) return;
        if (Math.abs(ZL.getImaginary()) > TOLERANCE * Z0) {
            message = "A quarter-wave transformer only works for a real load (XL = 0).";
            return;
        }
        double length = velocity / f0 / 4;
        String details = String.format(Locale.US, "  Z1 = %.2f Ω%n  Length = λ/4 = %s%n", Z1, RF.si(length, "m"))
            + extraDetails;
        solutions.add(new MatchingSolution(getName(), details, Z0, f0, length, practicality(),
            f -> RF.lineInput(ZL, Z1, Math.PI / 2 * f / f0),
            String.format(Locale.US, "Z1 = %.2f Ω", Z1), "λ/4 = " + RF.si(length, "m")));
    }

    /** Lines far outside the usual impedance range are too thin or too wide to make. */
    protected double practicality() { return Z1 >= 20 && Z1 <= 150 ? 1 : 0.3; }

    @Override
    public String getName() { return "Quarter Wave Transformer"; }
}
