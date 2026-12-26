import org.apache.commons.math3.complex.Complex;
import java.util.Locale;

/** Shared behaviour of the two lumped element (L-section) networks. */
public abstract class LumpedNetwork extends MatchingNetwork {

    protected LumpedNetwork(double Z0, Complex ZL, double f0) {
        super(Z0, ZL, f0);
    }

    /** Input impedance at f, given the series reactance and shunt susceptance at that frequency. */
    protected abstract Complex combine(double seriesX, double shuntB);

    /** Reactance at f of a part with reactance X at f0. Inductors rise with frequency, capacitors fall. */
    private double reactanceAt(double f, double X) {
        return X >= 0 ? X * f / f0 : X * f0 / f;
    }

    /** Susceptance at f of a part with susceptance B at f0. Capacitors rise with frequency, inductors fall. */
    private double susceptanceAt(double f, double B) {
        return B >= 0 ? B * f / f0 : B * f0 / f;
    }

    protected void addSolution(int number, double X, double B) {
        String seriesPart = seriesComponent(X);
        String shuntPart = shuntComponent(B);
        String details = String.format(Locale.US,
            "  Series: X = %.4f Ω, %s%n  Shunt:  B = %.6f S, %s%n", X, seriesPart, B, shuntPart);

        solutions.add(new MatchingSolution(getName() + ", solution " + number, details, Z0, f0, 0,
            practicality(X, B),
            f -> combine(reactanceAt(f, X), susceptanceAt(f, B)),
            seriesPart, shuntPart));
    }

    private boolean isZero(double normalised) { return Math.abs(normalised) < TOLERANCE; }

    private String seriesComponent(double X) {
        double w0 = 2 * Math.PI * f0;
        if (isZero(X / Z0)) return "not needed";
        return X > 0 ? "L = " + RF.si(X / w0, "H") : "C = " + RF.si(-1 / (w0 * X), "F");
    }

    private String shuntComponent(double B) {
        double w0 = 2 * Math.PI * f0;
        if (isZero(B * Z0)) return "not needed";
        return B > 0 ? "C = " + RF.si(B / w0, "F") : "L = " + RF.si(-1 / (w0 * B), "H");
    }

    /** Lumped parts work well up to about 1 GHz. Above that, they stop being small compared to a wavelength. */
    private double practicality(double X, double B) {
        double w0 = 2 * Math.PI * f0;
        double score = 1;
        if (f0 > 1e9) score = Math.max(0.1, 1 - Math.log10(f0 / 1e9) / Math.log10(6));
        double[] inductors = {X > 0 ? X / w0 : 0, B < 0 ? -1 / (w0 * B) : 0};
        double[] capacitors = {X < 0 ? -1 / (w0 * X) : 0, B > 0 ? B / w0 : 0};
        for (double L : inductors) if (L > 0 && (L < 0.5e-9 || L > 100e-6)) score *= 0.3;
        for (double C : capacitors) if (C > 0 && (C < 0.2e-12 || C > 1e-6)) score *= 0.3;
        return score;
    }
}
