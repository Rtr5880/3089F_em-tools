public class Phasor {
    private final double real;
    private final double imag;

    public Phasor(double real, double imag) {
        this.real = real;
        this.imag = imag;
    }

    // Basic arithmetic operations
    public Phasor add(Phasor other) {
        return new Phasor(this.real + other.real, this.imag + other.imag);
    }

    public Phasor minus(Phasor other) {
        return new Phasor(this.real - other.real, this.imag - other.imag);
    }

    public Phasor multiply(Phasor other) {
        return new Phasor(
            this.real * other.real - this.imag * other.imag,
            this.real * other.imag + this.imag * other.real
        );
    }

    public Phasor divide(Phasor other) {
        double denominator = other.real * other.real + other.imag * other.imag;
        return new Phasor(
            (this.real * other.real + this.imag * other.imag) / denominator,
            (this.imag * other.real - this.real * other.imag) / denominator
        );
    }

    // Square root of complex number
    public Phasor sqrt() {
        double magnitude = Math.sqrt(this.getMagnitude());
        double phase = this.getPhaseRad() / 2;
        return new Phasor(
            magnitude * Math.cos(phase),
            magnitude * Math.sin(phase)
        );
    }

    // Polar form constructor
    public static Phasor fromMagnitudePhase(double magnitude, double phaseDeg) {
        double phaseRad = Math.toRadians(phaseDeg);
        return new Phasor(
            magnitude * Math.cos(phaseRad),
            magnitude * Math.sin(phaseRad)
        );
    }

    public Phasor addPhase(double phaseRad) {
        double currentPhase = this.getPhaseRad();
        double newMagnitude = this.getMagnitude();
        double newPhase = currentPhase + phaseRad;
        return fromMagnitudePhase(newMagnitude, Math.toDegrees(newPhase));
    }

    // Getters
    public double getReal() { return real; }
    public double getImag() { return imag; }
    public double getMagnitude() { return Math.hypot(real, imag); }
    public double getPhaseRad() { return Math.atan2(imag, real); }

    @Override
    public String toString() {
        return String.format("%.3e V/m ∠ %.2f rad", 
            this.getMagnitude(), 
            this.getPhaseRad());
    }

    public Phasor reciprocal() {
        double denom = real*real + imag*imag;
        return new Phasor(real/denom, -imag/denom);
    }   
}