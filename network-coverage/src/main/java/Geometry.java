import java.util.ArrayList;
import java.util.List;

/**
 * Represents the ground geometry and antenna/soil parameters.
 * Supports reflection path computations.
 */
public class Geometry {
    // Antenna position
    private double antennaX;
    private double antennaY;
    private double antennaZ;

    // Soil properties
    private double soilSigma;
    private double soilEpsilonR;
    private double soilMuR;

    // Ground profile (piecewise linear)
    private final List<Double> xList;
    private final List<Double> zList;

    // Constructor
    public Geometry() {
        xList = new ArrayList<>();
        zList = new ArrayList<>();
    }

    // Antenna setters
    public void setAntennaPosition(double x, double y, double z) {
        this.antennaX = x;
        this.antennaY = y;
        this.antennaZ = z;
    }

    // Soil setters
    public void setSoilProperties(double sigma, double epsilonR, double muR) {
        this.soilSigma = sigma;
        this.soilEpsilonR = epsilonR;
        this.soilMuR = muR;
    }

    // Single soil property setters (optional)
    public void setSoilSigma(double sigma) { this.soilSigma = sigma; }
    public void setSoilEpsilonR(double epsilonR) { this.soilEpsilonR = epsilonR; }
    public void setSoilMuR(double muR) { this.soilMuR = muR; }

    // Ground profile points
    public void addPoint(double x, double z) {
        xList.add(x);
        zList.add(z);
    }

    // Getters
    public double getAntennaX() { return antennaX; }
    public double getAntennaY() { return antennaY; }
    public double getAntennaZ() { return antennaZ; }

    public double getSoilSigma() { return soilSigma; }
    public double getSoilEpsilonR() { return soilEpsilonR; }
    public double getSoilMuR() { return soilMuR; }

    public List<Double> getXList() { return xList; }
    public List<Double> getZList() { return zList; }

    /**
     * Linear interpolation to find ground elevation at x.
     */
    public double interpolateZ(double x) {
        if (x <= xList.get(0)) return zList.get(0);
        if (x >= xList.get(xList.size() - 1)) return zList.get(zList.size() - 1);

        for (int i = 0; i < xList.size() - 1; i++) {
            double x0 = xList.get(i), x1 = xList.get(i + 1);
            if (x >= x0 && x <= x1) {
                double z0 = zList.get(i), z1 = zList.get(i + 1);
                double t = (x - x0) / (x1 - x0);
                return z0 + t * (z1 - z0);
            }
        }
        return Double.NaN;
    }

    /**
     * Compute local ground slope dz/dx at x.
     */
    public double localSlope(double x) {
        if (x <= xList.get(0)) {
            return (zList.get(1) - zList.get(0)) / (xList.get(1) - xList.get(0));
        }
        if (x >= xList.get(xList.size() - 1)) {
            int n = xList.size();
            return (zList.get(n - 1) - zList.get(n - 2)) / (xList.get(n - 1) - xList.get(n - 2));
        }

        for (int i = 0; i < xList.size() - 1; i++) {
            double x0 = xList.get(i), x1 = xList.get(i + 1);
            if (x >= x0 && x <= x1) {
                return (zList.get(i + 1) - zList.get(i)) / (x1 - x0);
            }
        }
        return 0.0;
    }

    /**
     * Find single reflection point x-coordinate using image method.
     * Returns NaN if no reflection found.
     */
    public double findReflectionX(double imgX, double imgZ, double rxX, double rxZ) {
        double dx = rxX - imgX, dz = rxZ - imgZ;
        for (int i = 0; i < xList.size() - 1; i++) {
            double x0 = xList.get(i), z0 = zList.get(i);
            double x1 = xList.get(i + 1), z1 = zList.get(i + 1);
            double m = (z1 - z0) / (x1 - x0);
            double a = dz - m * dx;
            double b = z0 - imgZ + m * (imgX - x0);
            if (Math.abs(a) < 1e-8) continue;
            double t = b / a;
            if (t <= 0 || t >= 1) continue;
            double xi = imgX + t * dx;
            if (xi >= x0 && xi <= x1) return xi;
        }
        return Double.NaN;
    }

    /**
     * Recursively find all reflection points up to maxBounces.
     */
    public List<ReflectionPoint> findAllReflectionPoints(
            double imgX, double imgZ,
            double rxX, double rxZ,
            int maxBounces
    ) {
        List<ReflectionPoint> points = new ArrayList<>();
        double realTxZ = -imgZ; // Real transmitter height by mirror method
        findReflectionsRecursive(
                imgX, imgZ,
                rxX, rxZ,
                maxBounces, 1,
                points,
                imgX, realTxZ
        );
        return points;
    }

    /**
     * Recursive helper for finding multiple reflections.
     */
    private void findReflectionsRecursive(
            double startX, double startZ,
            double endX, double endZ,
            int maxBounces, int currentBounce,
            List<ReflectionPoint> results,
            double realTxX, double realTxZ
    ) {
        if (currentBounce > maxBounces) return;
        double dx = endX - startX, dz = endZ - startZ;

        for (int i = 0; i < xList.size() - 1; i++) {
            double x0 = xList.get(i), z0 = zList.get(i);
            double x1 = xList.get(i + 1), z1 = zList.get(i + 1);
            double m = (z1 - z0) / (x1 - x0);
            double a = dz - m * dx;
            double b = z0 - startZ + m * (startX - x0);
            if (Math.abs(a) < 1e-8) continue;
            double t = b / a;
            if (t <= 0 || t >= 1) continue;
            double xi = startX + t * dx;
            if (xi < x0 || xi > x1) continue;
            double zi = interpolateZ(xi);

            // Track first bounce
            double firstX = (currentBounce == 1) ? xi : results.get(results.size() - 1).getFirstX();
            double firstZ = (currentBounce == 1) ? zi : results.get(results.size() - 1).getFirstZ();

            // Compute total path length (tx -> bounces -> rx)
            double pathToFirst = (currentBounce == 1)
                    ? Math.hypot(xi - realTxX, zi - realTxZ)
                    : 0;
            double pathToReceiver = Math.hypot(endX - xi, endZ - zi);
            double totalPath = pathToFirst + pathToReceiver;

            results.add(new ReflectionPoint(
                    firstX, firstZ,
                    xi, zi,
                    currentBounce,
                    totalPath
            ));

            // Recurse if needed
            if (currentBounce < maxBounces) {
                double imgNextZ = 2 * zi - startZ; // mirror reflection for next bounce
                findReflectionsRecursive(
                        xi, zi, endX, endZ,
                        maxBounces, currentBounce + 1,
                        results,
                        realTxX, realTxZ
                );
            }
        }
    }
}
