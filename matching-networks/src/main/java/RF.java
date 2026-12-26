import org.apache.commons.math3.complex.Complex;
import java.util.Locale;
import java.util.function.DoubleFunction;

/** Transmission line formulas shared by all the matching networks. */
public final class RF {
    public static final double SPEED_OF_LIGHT = 299792458.0; // m/s

    private RF() { }

    /** Reflection coefficient seen by a line of impedance z0. */
    public static Complex reflectionCoefficient(Complex zin, double z0) {
        return zin.subtract(z0).divide(zin.add(z0));
    }

    /** Standing wave ratio, using the full complex reflection coefficient. */
    public static double swr(Complex zin, double z0) {
        double gamma = reflectionCoefficient(zin, z0).abs();
        if (Double.isNaN(gamma) || gamma >= 1) return Double.POSITIVE_INFINITY;
        return (1 + gamma) / (1 - gamma);
    }

    /**
     * Input impedance of a lossless line of electrical length betaL (radians).
     * Written with sin and cos so that it still works when tan(betaL) is infinite.
     */
    public static Complex lineInput(Complex zl, double z0, double betaL) {
        double c = Math.cos(betaL), s = Math.sin(betaL);
        Complex num = zl.multiply(c).add(new Complex(0, z0 * s));
        Complex den = new Complex(z0 * c, 0).add(zl.multiply(new Complex(0, s)));
        return num.divide(den).multiply(z0);
    }

    /** Input admittance of an open or short circuited stub. */
    public static Complex stubAdmittance(boolean open, double z0, double betaL) {
        double t = Math.tan(betaL);
        return open ? new Complex(0, t / z0) : new Complex(0, -1 / (z0 * t));
    }

    /**
     * Bandwidth in Hz around f0 where the SWR stays below the limit.
     * Searches outwards from f0, down to 0.01 f0 and up to 3 f0.
     */
    public static double bandwidth(DoubleFunction<Complex> zin, double z0, double f0, double maxSwr) {
        if (swr(zin.apply(f0), z0) > maxSwr) return 0;
        double step = f0 / 2000;
        double low = f0, high = f0;
        while (low - step > 0.01 * f0 && swr(zin.apply(low - step), z0) <= maxSwr) low -= step;
        while (high + step < 3 * f0 && swr(zin.apply(high + step), z0) <= maxSwr) high += step;
        return high - low;
    }

    /** Formats a value with an SI prefix, for example 3.898e-8 H as 38.98 nH. */
    public static String si(double value, String unit) {
        String[] prefixes = {"f", "p", "n", "µ", "m", "", "k", "M", "G"};
        if (value == 0 || Double.isNaN(value) || Double.isInfinite(value)) return value + " " + unit;
        int index = (int) Math.floor(Math.log10(Math.abs(value)) / 3) + 5;
        index = Math.max(0, Math.min(prefixes.length - 1, index));
        return String.format(Locale.US, "%.4g %s%s", value / Math.pow(1000, index - 5), prefixes[index], unit);
    }
}
