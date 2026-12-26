public class SimulationParameters {
    private double txPowerH;
    private double txPowerV;
    private double phaseShiftH; // In radians
    private double rxX;
    private double rxZ;  // Changed from rxY to match 2D requirements
     private int maxBounces = 1; // Default to single bounce

    public double getTxPowerH() { return txPowerH; }
    public void setTxPowerH(double txPowerH) { this.txPowerH = txPowerH; }

    public double getTxPowerV() { return txPowerV; }
    public void setTxPowerV(double txPowerV) { this.txPowerV = txPowerV; }

    public double getPhaseShiftH() { return phaseShiftH; }
    public void setPhaseShiftH(double phaseShiftH) { this.phaseShiftH = phaseShiftH; }

    public double getRxX() { return rxX; }
    public void setRxX(double rxX) { this.rxX = rxX; }

    public double getRxZ() { return rxZ; }
    public void setRxZ(double rxZ) { this.rxZ = rxZ; }

    // Add getter/setter for maxBounces
    public int getMaxBounces() { return maxBounces; }
    public void setMaxBounces(int maxBounces) { 
        this.maxBounces = Math.max(1, maxBounces); // At least 1 bounce
    }
}