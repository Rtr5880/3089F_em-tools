public class PlaneWave {
    private double[] E; // [Ex, Ey, Ez]
    private double[] H; // [Hx, Hy, Hz]
    private double frequency; // in Hz
    private double phaseShift; // in radians

    public PlaneWave(double[] E, double[] H, double frequency, double phaseShift) {
        this.E = E;
        this.H = H;
        this.frequency = frequency;
        this.phaseShift = phaseShift;
    }

    // Getters and Setters
    public double[] getE() { return E; }
    public double[] getH() { return H; }
    public double getFrequency() { return frequency; }
    public double getPhaseShift() { return phaseShift; }

    public void setE(double[] E) { this.E = E; }
    public void setH(double[] H) { this.H = H; }
    public void setFrequency(double frequency) { this.frequency = frequency; }
    public void setPhaseShift(double phaseShift) { this.phaseShift = phaseShift; }
}
