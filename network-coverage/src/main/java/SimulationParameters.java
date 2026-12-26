/** Everything the user has to enter, in SI units and radians. */
public class SimulationParameters {
    private final double txPowerV, txPowerH; // W
    private final double phaseShiftH;        // Radians, relative to V pol
    private final double frequency;          // Hz
    private final double rxX, rxZ;           // m
    private final int maxBounces;

    public SimulationParameters(double txPowerV, double txPowerH, double phaseShiftHDeg, double frequency,
                                double rxX, double rxZ, int maxBounces) {
        if (txPowerV < 0 || txPowerH < 0) throw new IllegalArgumentException("Transmit power can't be negative.");
        if (!(frequency > 0)) throw new IllegalArgumentException("The frequency must be greater than 0.");
        if (maxBounces < 1 || maxBounces > 3) {
            throw new IllegalArgumentException("The number of reflections must be 1, 2 or 3.");
        }
        this.txPowerV = txPowerV;
        this.txPowerH = txPowerH;
        this.phaseShiftH = Math.toRadians(phaseShiftHDeg);
        this.frequency = frequency;
        this.rxX = rxX;
        this.rxZ = rxZ;
        this.maxBounces = maxBounces;
    }

    public double getTxPowerV() { return txPowerV; }
    public double getTxPowerH() { return txPowerH; }
    public double getPhaseShiftH() { return phaseShiftH; }
    public double getFrequency() { return frequency; }
    public double getRxX() { return rxX; }
    public double getRxZ() { return rxZ; }
    public int getMaxBounces() { return maxBounces; }
}
