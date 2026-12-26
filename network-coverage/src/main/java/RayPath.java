import java.util.List;

/** A path from the transmitter to the receiver, with zero or more reflections off the ground. */
public class RayPath {
    private final List<double[]> points;  // {x, z}: transmitter, each reflection point, receiver
    private final List<double[]> normals; // Ground normal (x, y, z) at each reflection point
    private final double length;          // Total distance travelled (m)

    public RayPath(List<double[]> points, List<double[]> normals) {
        this.points = points;
        this.normals = normals;
        double total = 0;
        for (int i = 1; i < points.size(); i++) {
            total += Math.hypot(points.get(i)[0] - points.get(i - 1)[0], points.get(i)[1] - points.get(i - 1)[1]);
        }
        this.length = total;
    }

    public List<double[]> getPoints() { return points; }
    public List<double[]> getNormals() { return normals; }
    public double getLength() { return length; }
    public int getBounces() { return normals.size(); }

    /** Unit vector in the direction the wave leaves the transmitter. */
    public double[] getLaunchDirection() {
        double dx = points.get(1)[0] - points.get(0)[0], dz = points.get(1)[1] - points.get(0)[1];
        double distance = Math.hypot(dx, dz);
        return new double[] {dx / distance, 0, dz / distance};
    }

    boolean isSameAs(RayPath other) {
        if (points.size() != other.points.size()) return false;
        for (int i = 0; i < points.size(); i++) {
            double[] a = points.get(i), b = other.points.get(i);
            if (Math.hypot(a[0] - b[0], a[1] - b[1]) > 1e-6) return false;
        }
        return true;
    }
}
