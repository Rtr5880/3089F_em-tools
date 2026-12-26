import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Antenna position, soil properties and the ground profile, which is a series of straight sections. */
public class Geometry {
    private static final double TOLERANCE = 1e-9;

    private double antennaX, antennaY, antennaZ;
    private double soilSigma, soilEpsilonR = 1, soilMuR = 1;
    private final List<Double> xList = new ArrayList<>();
    private final List<Double> zList = new ArrayList<>();

    public void setAntennaPosition(double x, double y, double z) {
        this.antennaX = x;
        this.antennaY = y;
        this.antennaZ = z;
    }

    public void setSoilProperties(double sigma, double epsilonR, double muR) {
        this.soilSigma = sigma;
        this.soilEpsilonR = epsilonR;
        this.soilMuR = muR;
    }

    /** Adds a ground point, keeping them in order from left to right. */
    public void addPoint(double x, double z) {
        int i = xList.size();
        while (i > 0 && xList.get(i - 1) > x) i--;
        if (i > 0 && xList.get(i - 1) == x) {
            throw new IllegalArgumentException("The ground profile has two heights at x = " + x + ".");
        }
        xList.add(i, x);
        zList.add(i, z);
    }

    public double getAntennaX() { return antennaX; }
    public double getAntennaY() { return antennaY; }
    public double getAntennaZ() { return antennaZ; }
    public double getSoilSigma() { return soilSigma; }
    public double getSoilEpsilonR() { return soilEpsilonR; }
    public double getSoilMuR() { return soilMuR; }
    public List<Double> getXList() { return xList; }
    public List<Double> getZList() { return zList; }

    /** Ground height at x. The ground is taken as flat beyond the ends of the profile. */
    public double interpolateZ(double x) {
        return InterpolationUtils.linearInterpolation(xList, zList, x);
    }

    /** True if the ground gets in the way of a straight line between two points. */
    public boolean isBlocked(double x1, double z1, double x2, double z2) {
        double left = Math.min(x1, x2), right = Math.max(x1, x2);
        // Both lines are straight between ground points, so the ground can only poke through at one of them
        for (int i = 0; i < xList.size(); i++) {
            double x = xList.get(i);
            if (x <= left || x >= right) continue;
            double lineZ = z1 + (z2 - z1) * (x - x1) / (x2 - x1);
            if (zList.get(i) > lineZ + TOLERANCE * Math.max(1, Math.abs(lineZ))) return true;
        }
        return false;
    }

    /**
     * Finds every path that reflects off the ground up to maxBounces times, shortest first.
     *
     * Uses the image method: reflecting off a flat section looks the same as a straight line from a mirror
     * image of the source on the other side of it. Each section has its own mirror image, so this works on
     * ground of any height or slope.
     */
    public List<RayPath> findReflectionPaths(double txX, double txZ, double rxX, double rxZ, int maxBounces) {
        List<RayPath> paths = new ArrayList<>();
        List<double[]> images = new ArrayList<>();
        images.add(new double[] {txX, txZ});
        search(images, new ArrayList<>(), rxX, rxZ, maxBounces, paths);
        paths.sort(Comparator.comparingInt(RayPath::getBounces).thenComparingDouble(RayPath::getLength));
        return paths;
    }

    private void search(List<double[]> images, List<Integer> sections, double rxX, double rxZ,
                        int bouncesLeft, List<RayPath> paths) {
        if (bouncesLeft == 0) return;
        double[] source = images.get(images.size() - 1);
        int previous = sections.isEmpty() ? -1 : sections.get(sections.size() - 1);

        for (int i = 0; i < xList.size() - 1; i++) {
            if (i == previous || (previous >= 0 && !canSee(previous, i))) continue;
            double height = heightAbove(i, source[0], source[1]);
            if (height <= TOLERANCE) continue; // The source has to be on the open side of the section

            double[] n = normal(i);
            images.add(new double[] {source[0] - 2 * height * n[0], source[1] - 2 * height * n[2]});
            sections.add(i);
            RayPath path = trace(images, sections, rxX, rxZ);
            if (path != null && paths.stream().noneMatch(path::isSameAs)) paths.add(path);
            search(images, sections, rxX, rxZ, bouncesLeft - 1, paths);
            images.remove(images.size() - 1);
            sections.remove(sections.size() - 1);
        }
    }

    /** Works backwards from the receiver to find each reflection point. Returns null if the path isn't possible. */
    private RayPath trace(List<double[]> images, List<Integer> sections, double rxX, double rxZ) {
        List<double[]> points = new ArrayList<>(), normals = new ArrayList<>();
        double[] target = {rxX, rxZ};
        points.add(target);

        for (int k = sections.size() - 1; k >= 0; k--) {
            int i = sections.get(k);
            double[] image = images.get(k + 1);
            double targetHeight = heightAbove(i, target[0], target[1]);
            double imageHeight = heightAbove(i, image[0], image[1]);
            if (targetHeight <= TOLERANCE || imageHeight >= -TOLERANCE) return null;

            double t = targetHeight / (targetHeight - imageHeight);
            double[] hit = {target[0] + t * (image[0] - target[0]), target[1] + t * (image[1] - target[1])};
            if (hit[0] < xList.get(i) - TOLERANCE || hit[0] > xList.get(i + 1) + TOLERANCE) return null;
            if (isBlocked(target[0], target[1], hit[0], hit[1])) return null;
            points.add(0, hit);
            normals.add(0, normal(i));
            target = hit;
        }
        double[] transmitter = images.get(0);
        if (isBlocked(target[0], target[1], transmitter[0], transmitter[1])) return null;
        points.add(0, transmitter);
        return new RayPath(points, normals);
    }

    /** Two sections can only reflect onto each other if each has some part in front of the other. */
    private boolean canSee(int a, int b) {
        return isPartlyInFrontOf(a, b) && isPartlyInFrontOf(b, a);
    }

    private boolean isPartlyInFrontOf(int section, int i) {
        return heightAbove(section, xList.get(i), zList.get(i)) > TOLERANCE
            || heightAbove(section, xList.get(i + 1), zList.get(i + 1)) > TOLERANCE;
    }

    /** Unit vector pointing up and away from section i. */
    private double[] normal(int i) {
        double dx = xList.get(i + 1) - xList.get(i), dz = zList.get(i + 1) - zList.get(i);
        double length = Math.hypot(dx, dz);
        return new double[] {-dz / length, 0, dx / length};
    }

    /** Distance of a point from section i, extended as a straight line. Negative if it is below. */
    private double heightAbove(int i, double x, double z) {
        double[] n = normal(i);
        return (x - xList.get(i)) * n[0] + (z - zList.get(i)) * n[2];
    }
}
