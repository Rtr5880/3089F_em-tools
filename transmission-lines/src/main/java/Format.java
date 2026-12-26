import org.apache.commons.math3.complex.Complex;
import java.util.Locale;

/** Turns numbers into readable text. */
public final class Format {
    private Format() { }

    /** Formats a value with an SI prefix, for example 8.03e-11 F/m as 80.30 pF/m. */
    public static String si(double value, String unit) {
        if (Double.isInfinite(value)) return "∞";
        if (value == 0) return "0 " + unit;
        String[] prefixes = {"f", "p", "n", "µ", "m", "", "k", "M", "G"};
        int index = (int) Math.floor(Math.log10(Math.abs(value)) / 3) + 5;
        if (index < 0) return String.format(Locale.US, "%.3e %s", value, unit);
        index = Math.min(prefixes.length - 1, index);
        return String.format(Locale.US, "%.4g %s%s", value / Math.pow(1000, index - 5), prefixes[index], unit);
    }

    /** Formats a complex number as both a + jb and magnitude with angle. */
    public static String complex(Complex c, String unit) {
        if (c.isInfinite()) return "∞ (looks like an open circuit)";
        return String.format(Locale.US, "%.4f %s j%.4f %s  (%.4f ∠ %.2f°)", c.getReal(),
            c.getImaginary() < 0 ? "-" : "+", Math.abs(c.getImaginary()), unit, c.abs(), Math.toDegrees(c.getArgument()));
    }
}
