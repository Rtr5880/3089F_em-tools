import org.apache.commons.math3.complex.Complex;

public abstract class TxLineCalculator {
    // Private material properties (user-input values)
    private double mu_c;       // Permeability of the conductor (H/m) → μ_c
    private double sigma_c;    // Conductivity of the conductor (S/m) → σ_c
    private double f;          // Operating frequency (Hz) → f
    private double mu;         // Permeability of the insulating material (H/m) → μ
    private double epsilon_r;  // Relative permittivity (dimensionless) → ε_r
    private double epsilon;    // Absolute permittivity (F/m) → ε
    private double sigma;      // Conductivity of the insulating material (S/m) → σ

    // Constants for free space
    private static final double EPSILON_0 = 8.854e-12;  
    private static final double MU_0 = 4 * Math.PI * 1e-7;  

    // Constructor (Now takes ε_r and computes ε)
    public TxLineCalculator(double mu_c, double sigma_c, double f, double mu, double epsilon_r, double sigma) {
        this.mu_c = mu_c;
        this.sigma_c = sigma_c;
        this.f = f;
        this.mu = mu;
        this.epsilon_r = epsilon_r;
        this.epsilon = epsilon_r * EPSILON_0; // Compute absolute permittivity
        this.sigma = sigma;
    }

    // Getters for variables
    public double getMuC() { return mu_c; }  
    public double getSigmaC() { return sigma_c; }
    public double getFrequency() { return f; }
    public double getMu() { return mu; }  
    public double getSigma() { return sigma; }  
    public double getEpsilonR() { return epsilon_r; } // Return relative permittivity
    public double getEpsilon() { return epsilon; }  // Now computed automatically

    // Getters for constants
    public double getEpsilon0() { return EPSILON_0; }  
    public double getMu0() { return MU_0; }  

    // Compute Surface Resistance Rs = sqrt(pi * f * mu_c / sigma_c)
    public double getRs() {
        return Math.sqrt((Math.PI * f * mu_c) / sigma_c);
    }

    // Abstract methods for subclasses
    public abstract double getResistancePerUnitLength();  
    public abstract double getInductancePerUnitLength();  
    public abstract double getConductancePerUnitLength();  
    public abstract double getCapacitancePerUnitLength();  



    // Compute Propagation Constant 
    public Complex getPropagationConstant() {
        double R = getResistancePerUnitLength();
        double L = getInductancePerUnitLength();
        double G = getConductancePerUnitLength();
        double C = getCapacitancePerUnitLength();
        double omega = 2 * Math.PI * f;

        Complex RL = new Complex(R, omega * L);
        Complex GC = new Complex(G, omega * C);

        return RL.multiply(GC).sqrt();  
    }

    // Compute Characteristic Impedance Z_0
    public Complex getCharacteristicImpedance() {
        double R = getResistancePerUnitLength();
        double L = getInductancePerUnitLength();
        double G = getConductancePerUnitLength();
        double C = getCapacitancePerUnitLength();
        double omega = 2 * Math.PI * f;

        Complex numerator = new Complex(R, omega * L);
        Complex denominator = new Complex(G, omega * C);

        return numerator.divide(denominator).sqrt();
    }

    // Compute Phase Velocity 
    public double getPhaseVelocity() {
        double beta = getPropagationConstant().getImaginary();  
        return (2 * Math.PI * f) / beta;
    }

    // Compute Wavelength 
    public double getWavelength() {
        double beta = getPropagationConstant().getImaginary();  
        return 2 * Math.PI / beta;
    }

    // Compute Reflection Coefficient (Γ)
    public Complex getReflectionCoefficient(Complex ZL) {
        Complex Z0 = getCharacteristicImpedance(); // Characteristic impedance (complex)
        return ZL.subtract(Z0).divide(ZL.add(Z0)); // Γ = (ZL - Z0) / (ZL + Z0)
    }

    // Compute Voltage Standing Wave Ratio (VSWR)
    public double getVSWR(Complex ZL) {
        Complex gamma = getReflectionCoefficient(ZL);
        double gammaMag = gamma.abs(); // |Γ|
        return (1 + gammaMag) / (1 - gammaMag); // VSWR = (1 + |Γ|) / (1 - |Γ|)
    }

    // Compute Wave Impedance (Z_in) at distance d which can be replaced with l
    public Complex getWaveImpedance(Complex ZL, double d) {
        Complex Z0 = getCharacteristicImpedance();
        double beta = getPropagationConstant().getImaginary(); // β = Im(γ)
        Complex jBetaD = new Complex(0, beta * d); // jβd
        Complex tanBetaD = jBetaD.tan(); // tan(jβd)

        return Z0.multiply(ZL.add(Z0.multiply(tanBetaD)))
                 .divide(Z0.add(ZL.multiply(tanBetaD)));
    }

        // Compute Wave Impedance for a Short-Circuited Line (Z_in = jZ0 tan(βd))
    public Complex getWaveImpedanceShortCircuit(double d) {
        Complex Z0 = getCharacteristicImpedance();
        double beta = getPropagationConstant().getImaginary(); // β = Im(γ)
        Complex jBetaD = new Complex(0, beta * d);
        return Z0.multiply(jBetaD.tan()); // Z_in = jZ0 tan(βd)
    }

    // Compute Wave Impedance for an Open-Circuited Line (Z_in = -jZ0 cot(βd))
    public Complex getWaveImpedanceOpenCircuit(double d) {
        Complex Z0 = getCharacteristicImpedance();
        double beta = getPropagationConstant().getImaginary();
        Complex jBetaD = new Complex(0, beta * d);
        return Z0.divide(jBetaD.tan()).multiply(-1); // Z_in = -jZ0 cot(βd)
    }

    // Compute Reflection Coefficient for a Short Circuit (Γ = -1)
    public Complex getReflectionCoefficientShortCircuit() {
        return new Complex(-1, 0);
    }

    // Compute Reflection Coefficient for an Open Circuit (Γ = 1)
    public Complex getReflectionCoefficientOpenCircuit() {
        return new Complex(1, 0);
    }

    // Compute VSWR for Short/Open Circuit (Always Infinity)
    public double getVSWRShortOpen() {
        return Double.POSITIVE_INFINITY;
    }



}
