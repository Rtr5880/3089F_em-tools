import java.util.List;

public class ReflectionPoint {
    private final double firstX, firstZ; // First bounce point
    private final double lastX, lastZ;   // Final bounce point
    private final int bounceOrder;
    private final double totalPath;
    private final List<double[]> intermediatePoints; // New field for intermediate reflections

    public ReflectionPoint(double firstX, double firstZ, 
                           double lastX, double lastZ,
                           int bounceOrder, double totalPath) {
        this(firstX, firstZ, lastX, lastZ, bounceOrder, totalPath, null); // No intermediates
    }

    public ReflectionPoint(double firstX, double firstZ,
                           double lastX, double lastZ,
                           int bounceOrder, double totalPath,
                           List<double[]> intermediatePoints) {
        this.firstX = firstX;
        this.firstZ = firstZ;
        this.lastX = lastX;
        this.lastZ = lastZ;
        this.bounceOrder = bounceOrder;
        this.totalPath = totalPath;
        this.intermediatePoints = intermediatePoints;
    }

    // Getters
    public double getFirstX() { return firstX; }
    public double getFirstZ() { return firstZ; }
    public double getLastX() { return lastX; }
    public double getLastZ() { return lastZ; }
    public double getTotalPath() { return totalPath; }
    public int getBounceOrder() { return bounceOrder; }
    public List<double[]> getIntermediatePoints() { return intermediatePoints; } // New getter
}








