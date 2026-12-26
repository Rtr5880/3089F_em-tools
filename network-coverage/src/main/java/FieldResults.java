import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** All the field components at the receiver, and the totals. */
public class FieldResults {
    private final double frequency;
    private RayPath directPath; // Null if the ground blocks it
    private EMField directV = EMField.ZERO, directH = EMField.ZERO;
    private final List<RayPath> paths = new ArrayList<>();
    private final List<EMField> reflectedV = new ArrayList<>(), reflectedH = new ArrayList<>();

    public FieldResults(double frequency) {
        this.frequency = frequency;
    }

    void setDirect(RayPath path, EMField v, EMField h) {
        directPath = path;
        directV = v;
        directH = h;
    }

    void addReflection(RayPath path, EMField v, EMField h) {
        paths.add(path);
        reflectedV.add(v);
        reflectedH.add(h);
    }

    public double getFrequency() { return frequency; }
    public RayPath getDirectPath() { return directPath; }
    public EMField getDirectV() { return directV; }
    public EMField getDirectH() { return directH; }
    public List<RayPath> getPaths() { return paths; }
    public EMField getReflectedV(int i) { return reflectedV.get(i); }
    public EMField getReflectedH(int i) { return reflectedH.get(i); }

    /** Direct wave plus every reflected wave, both polarisations, added as vectors. */
    public EMField getTotal() {
        EMField total = directV.add(directH);
        for (int i = 0; i < paths.size(); i++) total = total.add(reflectedV.get(i)).add(reflectedH.get(i));
        return total;
    }

    /** Full results as text. */
    public String toReport() {
        StringBuilder out = new StringBuilder();
        out.append("All fields are peak phasors in global coordinates: x along the ground, z up, y into the page.\n\n");

        if (directPath == null) {
            out.append("DIRECT PATH\n  Blocked by the ground, so there is no direct wave.\n\n");
        } else {
            out.append(String.format(Locale.US, "DIRECT PATH (%.3f m)%n", directPath.getLength()));
            out.append("V pol\n").append(directV).append("\nH pol\n").append(directH).append("\n\n");
        }

        if (paths.isEmpty()) out.append("REFLECTED PATHS\n  None reach the receiver.\n\n");
        for (int i = 0; i < paths.size(); i++) {
            RayPath path = paths.get(i);
            out.append(String.format(Locale.US, "REFLECTED PATH %d (%.3f m, %d reflection%s)%n",
                i + 1, path.getLength(), path.getBounces(), path.getBounces() == 1 ? "" : "s"));
            for (int k = 1; k <= path.getBounces(); k++) {
                double[] point = path.getPoints().get(k);
                out.append(String.format(Locale.US, "  Reflects at x = %.3f m, z = %.3f m%n", point[0], point[1]));
            }
            out.append("V pol\n").append(reflectedV.get(i)).append("\nH pol\n").append(reflectedH.get(i)).append("\n\n");
        }

        EMField total = getTotal();
        ComplexVector e = total.getEField();
        out.append("TOTAL FIELD\n").append(total).append("\n");
        out.append(String.format(Locale.US, "  |E| = %.4e V/m%n%n", e.getMagnitude()));
        out.append("TOTAL E-FIELD IN THE TIME DOMAIN (V/m)\n");
        out.append("  Ex(t) = ").append(EMFieldCalculator.toTimeDomain(e.x, frequency)).append("\n");
        out.append("  Ey(t) = ").append(EMFieldCalculator.toTimeDomain(e.y, frequency)).append("\n");
        out.append("  Ez(t) = ").append(EMFieldCalculator.toTimeDomain(e.z, frequency)).append("\n");
        return out.toString();
    }
}
