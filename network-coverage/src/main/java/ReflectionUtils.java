public class ReflectionUtils {
    private static final double EPSILON_0 = 8.854187817e-12; // Vacuum permittivity (F/m)

    /**
     * Calculates complex reflection coefficient for ground reflections.
     * @param frequencyHz Frequency in Hz
     * @param isVPol True for vertical polarization, false for horizontal
     * @param soilSigma Soil conductivity (S/m)
     * @param soilEpsilonR Soil relative permittivity
     * @param soilMuR Soil relative permeability (usually 1)
     * @param grazingAngleDeg Grazing angle in degrees (angle above ground)
     * @return Complex reflection coefficient as a Phasor (real + j*imag)
     */
    public static Phasor calculateReflectionCoefficient(
        double frequencyHz, 
        boolean isVPol, 
        double soilSigma, 
        double soilEpsilonR, 
        double soilMuR, 
        double grazingAngleDeg
    ) {
        // Convert grazing angle to incidence angle (from normal)
        double thetaGrazingRad = Math.toRadians(grazingAngleDeg);
        double thetaIncidenceRad = Math.PI/2 - thetaGrazingRad;

        // Complex permittivity of soil: ε = ε' - jσ/(ωε0)
        double omega = 2 * Math.PI * frequencyHz;
        double epsilonReal = soilEpsilonR;
        double epsilonImag = soilSigma / (omega * EPSILON_0);
        Phasor epsilon = new Phasor(epsilonReal, -epsilonImag); // Negative imaginary term

        // Fresnel equations
        double sinThetaI = Math.sin(thetaIncidenceRad);
        Phasor sinSquared = new Phasor(sinThetaI * sinThetaI, 0);
        Phasor sqrtTerm = epsilon.minus(sinSquared).sqrt();

        Phasor numerator, denominator;
        if (isVPol) {
            Phasor cosThetaI = new Phasor(Math.cos(thetaIncidenceRad), 0);
            numerator = epsilon.multiply(cosThetaI).minus(sqrtTerm);
            denominator = epsilon.multiply(cosThetaI).add(sqrtTerm);
        } else {
            Phasor cosThetaI = new Phasor(Math.cos(thetaIncidenceRad), 0);
            numerator = cosThetaI.minus(sqrtTerm);
            denominator = cosThetaI.add(sqrtTerm);
        }

        return numerator.divide(denominator);
    }
}