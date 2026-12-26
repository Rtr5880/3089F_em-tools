import org.apache.commons.math3.complex.Complex;

/** Single stub network made from PCB tracks. */
public class SingleStubMicrostrip extends SingleStub {
    private final double width;

    public SingleStubMicrostrip(double Z0, Complex ZL, double f0, double er, double height) {
        super(Z0, ZL, f0, Microstrip.velocity(Z0, er, height),
            "  Track width (line and stub): " + RF.si(Microstrip.width(Z0, er, height), "m") + "\n");
        this.width = Microstrip.width(Z0, er, height);
    }

    public double getWidth() { return width; }

    @Override
    public String getName() { return "Microstrip Single Stub"; }
}
