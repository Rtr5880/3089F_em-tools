import org.apache.commons.math3.complex.Complex;
import java.util.function.DoubleFunction;

/** One complete design: its values, and its input impedance at any frequency. */
public class MatchingSolution {
    public static final double SWR_LIMIT = 2.0; // Defines the edge of the matched band

    private final String name;
    private final String details;
    private final double z0;
    private final double f0;
    private final double length;       // Total length of line used (m), 0 for lumped networks
    private final double practicality; // 1 = easy to build, 0 = not realistic
    private final DoubleFunction<Complex> inputImpedance;
    private final String[] labels;     // Values to write on the circuit diagram

    public MatchingSolution(String name, String details, double z0, double f0, double length,
                            double practicality, DoubleFunction<Complex> inputImpedance, String... labels) {
        this.name = name;
        this.details = details;
        this.z0 = z0;
        this.f0 = f0;
        this.length = length;
        this.practicality = practicality;
        this.inputImpedance = inputImpedance;
        this.labels = labels;
    }

    public String getName() { return name; }
    public String getDetails() { return details; }
    public double getZ0() { return z0; }
    public double getF0() { return f0; }
    public double getLength() { return length; }
    public double getPracticality() { return practicality; }
    public String[] getLabels() { return labels; }

    public Complex inputImpedance(double frequency) { return inputImpedance.apply(frequency); }
    public double swr(double frequency) { return RF.swr(inputImpedance(frequency), z0); }

    /** Bandwidth in Hz where the SWR is below 2. */
    public double getBandwidth() { return RF.bandwidth(inputImpedance, z0, f0, SWR_LIMIT); }

    @Override
    public String toString() { return name; }
}
