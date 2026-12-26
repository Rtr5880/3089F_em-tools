import org.apache.commons.math3.complex.Complex;
import java.util.ArrayList;
import java.util.List;

/** Common parts of every matching network: inputs, checks and the list of solutions. */
public abstract class MatchingNetwork {
    protected static final double TOLERANCE = 1e-9;

    protected final double Z0;
    protected final Complex ZL;
    protected final double f0;
    protected final List<MatchingSolution> solutions = new ArrayList<>();
    protected String message = ""; // Explains why there are no solutions

    protected MatchingNetwork(double Z0, Complex ZL, double f0) {
        if (!(Z0 > 0)) throw new IllegalArgumentException("Z0 must be greater than 0 Ω.");
        if (!(f0 > 0)) throw new IllegalArgumentException("The frequency must be greater than 0.");
        if (!(ZL.getReal() > 0)) {
            throw new IllegalArgumentException(
                "RL must be greater than 0 Ω. A load with no resistance absorbs no power, so it can't be matched.");
        }
        this.Z0 = Z0;
        this.ZL = ZL;
        this.f0 = f0;
    }

    /** True if the load already equals Z0, so no network is needed. */
    protected boolean alreadyMatched() {
        if (ZL.subtract(Z0).abs() < TOLERANCE * Z0) {
            message = "The load already equals Z0, so no matching network is needed.";
            return true;
        }
        return false;
    }

    public abstract String getName();

    public List<MatchingSolution> getSolutions() { return solutions; }
    public String getMessage() { return message; }

    public String getOutput() {
        if (solutions.isEmpty()) return getName() + "\n" + message + "\n";
        StringBuilder output = new StringBuilder();
        for (MatchingSolution s : solutions) {
            output.append(s.getName()).append("\n").append(s.getDetails());
            output.append(String.format(java.util.Locale.US, "  SWR at f0: %.3f%n", s.swr(f0)));
            output.append("  Bandwidth (SWR < 2): ").append(RF.si(s.getBandwidth(), "Hz")).append("\n\n");
        }
        return output.toString();
    }
}
