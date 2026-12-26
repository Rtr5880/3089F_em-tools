import org.apache.commons.math3.complex.Complex;
import java.util.Locale;

/** A length of line followed by one open or short circuited shunt stub, all of impedance Z0. */
public class SingleStub extends MatchingNetwork {

    public SingleStub(double Z0, Complex ZL, double f0) {
        this(Z0, ZL, f0, RF.SPEED_OF_LIGHT, "");
    }

    /** Used by the microstrip version, where waves travel more slowly than in air. */
    protected SingleStub(double Z0, Complex ZL, double f0, double velocity, String extraDetails) {
        super(Z0, ZL, f0);
        if (alreadyMatched()) return;
        double wavelength = velocity / f0;
        int number = 1;
        for (double d : stubPositions()) {
            // Susceptance of the load seen through the line. The stub has to cancel it.
            double B = RF.lineInput(ZL, Z0, 2 * Math.PI * d).reciprocal().getImaginary();
            double open = wrap(-Math.atan(B * Z0) / (2 * Math.PI));
            double shorted = wrap(Math.atan(1 / (B * Z0)) / (2 * Math.PI));
            addSolution(number, d, open, true, wavelength, extraDetails);
            addSolution(number, d, shorted, false, wavelength, extraDetails);
            number++;
        }
    }

    @Override
    public String getName() { return "Single Stub Matching"; }

    /** Distances from the load, in wavelengths, where the real part of the admittance equals 1/Z0. */
    private double[] stubPositions() {
        double RL = ZL.getReal(), XL = ZL.getImaginary();
        // Pozar section 5.2: a t² + b t + c = 0, with t = tan(2πd)
        double a = Z0 * (RL - Z0);
        double b = -2 * XL * Z0;
        double c = RL * Z0 - RL * RL - XL * XL;

        if (Math.abs(RL - Z0) < TOLERANCE * Z0) {
            // The equation is no longer quadratic. The second solution is t = infinity, or d = λ/4.
            return new double[] {distance(-XL / (2 * Z0)), 0.25};
        }
        double root = Math.sqrt(b * b - 4 * a * c);
        double q = -0.5 * (b + (b >= 0 ? root : -root)); // Avoids subtracting two nearly equal numbers
        return new double[] {distance(q / a), distance(c / q)};
    }

    private static double distance(double t) {
        double d = Math.atan(t) / (2 * Math.PI);
        return d >= 0 ? d : d + 0.5;
    }

    /** Stub lengths repeat every half wavelength, so use the shortest positive one. */
    private static double wrap(double length) {
        return length > 0 ? length : length + 0.5;
    }

    private void addSolution(int number, double d, double stub, boolean open, double wavelength, String extraDetails) {
        String type = open ? "open" : "short";
        String details = String.format(Locale.US,
            "  Distance from load: d = %.5f λ = %s%n  %s circuit stub: l = %.5f λ = %s%n",
            d, RF.si(d * wavelength, "m"), open ? "Open" : "Short", stub, RF.si(stub * wavelength, "m"))
            + extraDetails;
        solutions.add(new MatchingSolution(getName() + ", solution " + number + " (" + type + ")", details,
            Z0, f0, (d + stub) * wavelength, practicality(),
            f -> {
                double scale = 2 * Math.PI * f / f0;
                Complex line = RF.lineInput(ZL, Z0, d * scale).reciprocal();
                return line.add(RF.stubAdmittance(open, Z0, stub * scale)).reciprocal();
            },
            String.format(Locale.US, "d = %.5f λ", d), String.format(Locale.US, "l = %.5f λ", stub), type));
    }

    protected double practicality() { return 1; }
}
