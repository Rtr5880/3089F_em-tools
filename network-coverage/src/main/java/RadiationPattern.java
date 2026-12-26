import java.util.ArrayList;
import java.util.List;

/** Normalised radiation pattern F(θ) (relative power, 0 to 1) and maximum directivity. */
public class RadiationPattern {

    /** Direction that θ = 0 points in. */
    public enum AngleReference {
        VERTICAL("Vertical (z axis)"), HORIZONTAL("Horizontal (x axis)");

        private final String label;
        AngleReference(String label) { this.label = label; }

        @Override
        public String toString() { return label; }
    }

    private double frequency;   // Hz, as given in the file
    private double directivity; // Linear, not dB
    private AngleReference angleReference = AngleReference.VERTICAL;
    private final List<Double> theta = new ArrayList<>(); // Degrees
    private final List<Double> f = new ArrayList<>();

    /** Adds a point, keeping the angles in order. */
    public void addDataPoint(double thetaDeg, double value) {
        int i = theta.size();
        while (i > 0 && theta.get(i - 1) > thetaDeg) i--;
        if (i > 0 && theta.get(i - 1) == thetaDeg) {
            f.set(i - 1, value);
            return;
        }
        theta.add(i, thetaDeg);
        f.add(i, value);
    }

    public void setFrequency(double frequency) { this.frequency = frequency; }
    public void setDirectivity(double directivity) { this.directivity = directivity; }
    public void setAngleReference(AngleReference reference) { this.angleReference = reference; }

    public double getFrequency() { return frequency; }
    public double getDirectivity() { return directivity; }
    public AngleReference getAngleReference() { return angleReference; }
    public List<Double> getTheta() { return theta; }
    public List<Double> getF() { return f; }

    /** Pattern value in the direction (dx, dz). */
    public double valueTowards(double dx, double dz) {
        double angle = Math.toDegrees(angleReference == AngleReference.VERTICAL
            ? Math.atan2(dx, dz) : Math.atan2(dz, dx)); // -180 to 180
        return valueAt(angle);
    }

    /** Files may cover 0 to 180 (assumed symmetric), -180 to 180, or 0 to 360 degrees. */
    double valueAt(double angle) {
        double first = theta.get(0), last = theta.get(theta.size() - 1);
        if (first >= 0 && last <= 180) {
            angle = Math.abs(angle);
        } else if (first >= 0 && angle < 0) {
            angle += 360;
        }
        // A full circle that stops just short of its start, such as 0 to 350: join the ends
        if (last - first > 300 && angle > last) {
            double t = (angle - last) / (first + 360 - last);
            return f.get(f.size() - 1) + t * (f.get(0) - f.get(f.size() - 1));
        }
        return InterpolationUtils.linearInterpolation(theta, f, angle);
    }
}
