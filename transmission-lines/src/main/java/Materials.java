/** Properties of the conductors and of the insulation between them. */
public class Materials {
    public static final double COPPER = 5.8e7; // S/m

    public final double sigmaC;   // Conductivity of the conductors (S/m)
    public final double epsilonR; // Relative permittivity of the insulation
    public final double muR;      // Relative permeability of the insulation
    public final double sigma;    // Conductivity of the insulation (S/m)

    public Materials(double sigmaC, double epsilonR, double muR, double sigma) {
        if (!(sigmaC > 0)) throw new IllegalArgumentException("The conductor conductivity must be greater than 0.");
        if (!(epsilonR >= 1)) throw new IllegalArgumentException("The relative permittivity must be 1 or more.");
        if (!(muR > 0)) throw new IllegalArgumentException("The relative permeability must be greater than 0.");
        if (!(sigma >= 0)) throw new IllegalArgumentException("The insulation conductivity can't be negative.");
        this.sigmaC = sigmaC;
        this.epsilonR = epsilonR;
        this.muR = muR;
        this.sigma = sigma;
    }
}
