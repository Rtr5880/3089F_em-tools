import org.apache.commons.math3.complex.Complex;

public class TwoWire extends TxLineCalculator {
    private double d; // Diameter of the wire (m)
    private double D; // Distance between the centers (m)

    // Constructor
    public TwoWire(double mu_c, double sigma_c, double f, double mu, double epsilon_r, double sigma, double d, double D) {
        super(mu_c, sigma_c, f, mu, epsilon_r, sigma);
        this.d = d;
        this.D = D;
    }

    @Override
    public double getResistancePerUnitLength() {
        return (2 * getRs()) / (Math.PI * d);
    }

    @Override
    public double getInductancePerUnitLength() {
        double k = D / d; // Ratio (D/d)

        if (Math.pow(k, 2) > 1) { // FIXED: Corrected condition for large D/d
            return (getMu() / Math.PI) * Math.log(k + Math.sqrt((k * k) - 1));
        } else {
            return (getMu() / Math.PI) * Math.log(2 * k);
        }
    }

    @Override
    public double getConductancePerUnitLength() {
        double k = D / d;

        if (Math.pow(k, 2) > 1) { // FIXED
            return (Math.PI * getSigma()) / Math.log(k + Math.sqrt((k * k) - 1));
        } else {
            return (Math.PI * getSigma()) / Math.log(2 * k);
        }
    }

    @Override
    public double getCapacitancePerUnitLength() {
        double k = D / d;

        if (Math.pow(k, 2) > 1) { // FIXED
            return (Math.PI * getEpsilon()) / Math.log(k + Math.sqrt((k * k) - 1));
        } else {
            return (Math.PI * getEpsilon()) / Math.log(2 * k);
        }
    }

    @Override
    public Complex getPropagationConstant() {
        return super.getPropagationConstant();
    }

    @Override
    public Complex getCharacteristicImpedance() {
        return super.getCharacteristicImpedance();
    }

    @Override
    public double getPhaseVelocity() {
        return super.getPhaseVelocity();
    }

    @Override
    public double getWavelength() {
        return super.getWavelength();
    }

    //  Override to use local parameters
    @Override
    public Complex getReflectionCoefficient(Complex ZL) { 
        Complex Z0 = getCharacteristicImpedance(); // Uses local transmission line Z0
        return ZL.subtract(Z0).divide(ZL.add(Z0)); 
    }

    //  Override to use local parameters
    @Override
    public double getVSWR(Complex ZL) {
        double gammaMag = getReflectionCoefficient(ZL).abs();
        return (1 + gammaMag) / (1 - gammaMag);
    }

    //  Override to use local parameters
    @Override
    public Complex getWaveImpedance(Complex ZL, double d) {
        Complex Z0 = getCharacteristicImpedance(); // Uses local Z0
        double beta = getPropagationConstant().getImaginary(); // β = Im(γ)
        Complex jBetaD = new Complex(0, beta * d);
        Complex tanBetaD = jBetaD.tan();

        return Z0.multiply(ZL.add(Z0.multiply(tanBetaD)))
                 .divide(Z0.add(ZL.multiply(tanBetaD)));
    }
    public void printBasicParameters() {
        System.out.println("Coaxial Transmission Line Parameters:");
        System.out.println();
        System.out.println("R' = " + getResistancePerUnitLength() + " Ohm/m");
        System.out.println("L' = " + getInductancePerUnitLength() + " H/m");
        System.out.println("G' = " + getConductancePerUnitLength() + " S/m");
        System.out.println("C' = " + getCapacitancePerUnitLength() + " F/m");
        System.out.println();
        System.out.println("(Propagation Constant) = " + formatComplex(getPropagationConstant()));
        System.out.println("Z₀ (Characteristic Impedance) = " + formatComplex(getCharacteristicImpedance()) + "Ohm");
        System.out.println("vₚ (Phase Velocity) = " + getPhaseVelocity() + " m/s");
        System.out.println("λ (Wavelength) = " + getWavelength() + " m");
        System.out.println();
    }
    
    // ✅ New method for parameters that require ZL and d
    public void printLoadDependentParameters(Complex ZL, double d) {
        System.out.println("Γ (Reflection Coefficient) = " + formatComplex(getReflectionCoefficient(ZL)));
        System.out.println("VSWR = " + getVSWR(ZL));
        System.out.println("Z_in (Wave Impedance at d=" + d + " m) = " + formatComplex(getWaveImpedance(ZL, d)));
    }
    
    // ✅ Helper method to format complex numbers as a + jb
    private String formatComplex(Complex c) {
        return String.format("%.6f + j%.6f", c.getReal(), c.getImaginary());
    }
    
    

    }

