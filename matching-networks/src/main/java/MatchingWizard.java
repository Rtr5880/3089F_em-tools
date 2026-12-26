import org.apache.commons.math3.complex.Complex;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Designs every suitable network, then ranks the solutions by how good they are to build. */
public class MatchingWizard {

    /** What the user cares about most. */
    public enum Goal {
        BALANCED("Balanced", 0.6),
        BANDWIDTH("Widest bandwidth", 0.95),
        SIZE("Smallest size", 0.1);

        final String label;
        final double bandwidthWeight; // The rest of the weight goes to size

        Goal(String label, double bandwidthWeight) {
            this.label = label;
            this.bandwidthWeight = bandwidthWeight;
        }

        @Override
        public String toString() { return label; }
    }

    private static final double GOOD_BANDWIDTH = 0.5; // 50% of f0 earns full marks
    private static final double LARGE_SIZE = 0.15;    // 15 cm of line earns none

    private final List<MatchingNetwork> networks = new ArrayList<>();
    private final List<MatchingSolution> ranked = new ArrayList<>();
    private final Goal goal;

    /** Set er and height to null if the network won't be built on a PCB. */
    public MatchingWizard(double Z0, Complex ZL, double f0, Double er, Double height, Goal goal) {
        this.goal = goal;
        networks.add(new LumpedShuntFirst(Z0, ZL, f0));
        networks.add(new LumpedSeriesFirst(Z0, ZL, f0));
        if (er != null && height != null) {
            networks.add(new QuarterWaveTransformerMicrostrip(Z0, ZL, f0, er, height));
            networks.add(new SingleStubMicrostrip(Z0, ZL, f0, er, height));
        } else {
            networks.add(new QuarterWaveTransformer(Z0, ZL, f0));
            networks.add(new SingleStub(Z0, ZL, f0));
        }
        for (MatchingNetwork network : networks) {
            for (MatchingSolution s : network.getSolutions()) {
                if (s.swr(f0) < 1.05) ranked.add(s);
            }
        }
        ranked.sort(Comparator.comparingDouble(this::score).reversed());
    }

    /** Score from 0 to 100: bandwidth and size, scaled down if the design is hard to build. */
    public double score(MatchingSolution s) {
        double bandwidth = Math.min(1, s.getBandwidth() / s.getF0() / GOOD_BANDWIDTH);
        double size = 1 - Math.min(1, s.getLength() / LARGE_SIZE);
        return 100 * s.getPracticality()
            * (goal.bandwidthWeight * bandwidth + (1 - goal.bandwidthWeight) * size);
    }

    public List<MatchingSolution> getRanked() { return ranked; }
    public MatchingSolution getBest() { return ranked.isEmpty() ? null : ranked.get(0); }
    public List<MatchingNetwork> getNetworks() { return networks; }
}
