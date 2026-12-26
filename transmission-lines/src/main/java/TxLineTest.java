import org.apache.commons.math3.complex.Complex;

public class TxLineTest {
    public static void main(String[] args) {
        // Test Parameters
        double mu_c = 4 * Math.PI * 1e-7;  // Copper permeability (H/m)
        double sigma_c = 5.8e7;  // Copper conductivity (S/m)
        double f = 1e9;  // Frequency = 1 GHz
        double mu = mu_c; // Assume same as conductor
        double epsilon = 8.854e-12;  // Free space permittivity (F/m)
        double sigma = 1e-4; // Dielectric conductivity (S/m)
        Complex ZL = new Complex(50, 25); // Example Load Impedance (50 + j25 Ω)
        double d = 0.05; // Distance from load (5 cm)

        // ✅ Test Coaxial Transmission Line
        Coaxial coaxial = new Coaxial(mu_c, sigma_c, f, mu, epsilon, sigma, 0.001, 0.005);
        System.out.println("*** Coaxial Transmission Line ***");
        coaxial.printBasicParameters();
        System.out.println("------------------------------------------------------------------");
        coaxial.printLoadDependentParameters(ZL, d);
        System.out.println("******************************************************************************************************************");

        // ✅ Test Two-Wire Transmission Line
        TwoWire twoWire = new TwoWire(mu_c, sigma_c, f, mu, epsilon, sigma, 0.002, 0.01);
        System.out.println("*** Two-Wire Transmission Line ***");
        twoWire.printBasicParameters();
        System.out.println("------------------------------------------------------------------");
        twoWire.printLoadDependentParameters(ZL, d);
        System.out.println("******************************************************************************************************************");

        // ✅ Test Parallel-Plate Transmission Line
        ParallelPlate parallelPlate = new ParallelPlate(mu_c, sigma_c, f, mu, epsilon, sigma, 0.01, 0.002);
        System.out.println("*** Parallel-Plate Transmission Line ***");
        parallelPlate.printBasicParameters();
        System.out.println("------------------------------------------------------------------");
        parallelPlate.printLoadDependentParameters(ZL, d);
        System.out.println("******************************************************************************************************************");
    }
}
