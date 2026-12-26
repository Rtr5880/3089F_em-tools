import org.apache.commons.math3.complex.Complex;

/** Quarter-wave transformer made from a PCB track. */
public class QuarterWaveTransformerMicrostrip extends QuarterWaveTransformer {
    private final double width;

    public QuarterWaveTransformerMicrostrip(double Z0, Complex ZL, double f0, double er, double height) {
        super(Z0, ZL, f0, Microstrip.velocity(Math.sqrt(Z0 * ZL.getReal()), er, height),
            "  Transformer track width: " + RF.si(Microstrip.width(Math.sqrt(Z0 * ZL.getReal()), er, height), "m")
            + "\n  Z0 track width: " + RF.si(Microstrip.width(Z0, er, height), "m") + "\n");
        this.width = Microstrip.width(Z1, er, height);
    }

    public double getWidth() { return width; }

    @Override
    protected double practicality() {
        return Z1 >= 20 && Z1 <= 120 ? 1 : 0.3;
    }

    @Override
    public String getName() { return "Microstrip Quarter Wave Transformer"; }
}
