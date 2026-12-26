import org.apache.commons.math3.complex.Complex;

/** What the line is connected to. The impedance can change with frequency. */
public class Load {

    public enum Type {
        FIXED("Fixed impedance R + jX", "Reactance X (Ω)"),
        SERIES_RL("R and L in series", "Inductance (nH)"),
        SERIES_RC("R and C in series", "Capacitance (pF)"),
        PARALLEL_RC("R and C in parallel", "Capacitance (pF)"),
        SHORT("Short circuit", null),
        OPEN("Open circuit", null);

        private final String label;
        public final String secondInput; // Name of the second value, or null if none is needed

        Type(String label, String secondInput) {
            this.label = label;
            this.secondInput = secondInput;
        }

        @Override
        public String toString() { return label; }
    }

    private final Type type;
    private final double r; // Ω
    private final double x; // Ω, H or F, depending on the type

    public Load(Type type, double r, double x) {
        if (type.secondInput != null && !(r >= 0)) {
            throw new IllegalArgumentException("The load resistance can't be negative.");
        }
        if ((type == Type.SERIES_RL && x < 0) || ((type == Type.SERIES_RC || type == Type.PARALLEL_RC) && !(x > 0))) {
            throw new IllegalArgumentException("The load's " + (type == Type.SERIES_RL ? "inductance can't be negative."
                : "capacitance must be greater than 0."));
        }
        this.type = type;
        this.r = r;
        this.x = x;
    }

    public static Load fixed(double r, double x) { return new Load(Type.FIXED, r, x); }
    public static Load shortCircuit() { return new Load(Type.SHORT, 0, 0); }
    public static Load openCircuit() { return new Load(Type.OPEN, 0, 0); }

    public boolean isOpen() { return type == Type.OPEN; }

    public Complex impedanceAt(double f) {
        double w = 2 * Math.PI * f;
        switch (type) {
            case FIXED: return new Complex(r, x);
            case SERIES_RL: return new Complex(r, w * x);
            case SERIES_RC: return new Complex(r, -1 / (w * x));
            case PARALLEL_RC: return new Complex(r, 0).divide(new Complex(1, w * x * r));
            case SHORT: return Complex.ZERO;
            default: return Complex.INF;
        }
    }
}
