/** Fresnel reflection coefficients for a wave in air hitting lossy ground (Ulaby section 8-4). */
public class ReflectionUtils {
    private static final double EPSILON_0 = 8.8541878128e-12; // F/m

    /**
     * @param parallel     true for the E-field parallel to the plane of incidence (V pol),
     *                     false for perpendicular to it (H pol)
     * @param incidenceRad angle between the wave and the ground's normal, so 0 is straight down
     */
    public static Phasor reflectionCoefficient(
        double frequencyHz, boolean parallel,
        double soilSigma, double soilEpsilonR, double soilMuR,
        double incidenceRad
    ) {
        // Complex relative permittivity: ε = ε' - jσ/(ω ε0)
        double omega = 2 * Math.PI * frequencyHz;
        Phasor epsilon = new Phasor(soilEpsilonR, -soilSigma / (omega * EPSILON_0));

        double cosI = Math.cos(incidenceRad), sinI = Math.sin(incidenceRad);
        // n² = ε μ, and root = n cos(transmitted angle)
        Phasor root = epsilon.scale(soilMuR).minus(new Phasor(sinI * sinI, 0)).sqrt();

        if (parallel) {
            // (η2 cosθt - η1 cosθi) / (η2 cosθt + η1 cosθi)
            Phasor term = epsilon.scale(cosI);
            return root.minus(term).divide(root.add(term));
        }
        // (η2 cosθi - η1 cosθt) / (η2 cosθi + η1 cosθt)
        Phasor term = new Phasor(soilMuR * cosI, 0);
        return term.minus(root).divide(term.add(root));
    }
}
