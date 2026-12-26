import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.apache.commons.math3.complex.Complex;

public class TransmissionLineListener implements ActionListener {
    private TransmissionLineGUI gui;
    private TxLineCalculator txLine;

    public TransmissionLineListener(TransmissionLineGUI gui) {
        this.gui = gui;
        this.gui.getCalculateBasicButton().addActionListener(this);
        this.gui.getCalculateLoadButton().addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        try {
            String actionCommand = e.getActionCommand();
            
            String selectedLine = gui.getSelectedLineType();
            double mu_c = 4 * Math.PI * 1e-7;
            double sigma_c = gui.getSigmaC();
            double frequency = gui.getFrequency();
            double mu = 4 * Math.PI * 1e-7;
            double epsilon_r = gui.getEpsilonR();
            double sigma = gui.getSigma();
            double dim1 = gui.getDim1();
            double dim2 = gui.getDim2();

            if (selectedLine.equals("Coaxial")) {
                txLine = new Coaxial(mu_c, sigma_c, frequency, mu, epsilon_r, sigma, dim1, dim2);
            } else if (selectedLine.equals("TwoWire")) {
                txLine = new TwoWire(mu_c, sigma_c, frequency, mu, epsilon_r, sigma, dim1, dim2);
            } else {
                txLine = new ParallelPlate(mu_c, sigma_c, frequency, mu, epsilon_r, sigma, dim1, dim2);
            }

            if (actionCommand.equals("Calculate Basic Parameters")) {
                String results = "R' = " + txLine.getResistancePerUnitLength() + " Ω/m\n"
                               + "L' = " + txLine.getInductancePerUnitLength() + " H/m\n"
                               + "G' = " + txLine.getConductancePerUnitLength() + " S/m\n"
                               + "C' = " + txLine.getCapacitancePerUnitLength() + " F/m\n\n"
                               + "(Propagation Constant) = " + formatComplex(txLine.getPropagationConstant()) + "\n"
                               + "Z₀ (Characteristic Impedance) = " + formatComplex(txLine.getCharacteristicImpedance()) + "\n"
                               + "vₚ (Phase Velocity) = " + txLine.getPhaseVelocity() + " m/s\n"
                               + "λ (Wavelength) = " + txLine.getWavelength() + " m";
                gui.setBasicResults(results);
            } else if (actionCommand.equals("Calculate Load Parameters")) {
                Complex ZL = new Complex(gui.getZLReal(), gui.getZLImag());
                double d = gui.getD();

                String loadResults = "Γ (Reflection Coefficient) = " + formatComplex(txLine.getReflectionCoefficient(ZL)) + "\n"
                                   + "VSWR = " + txLine.getVSWR(ZL) + "\n"
                                   + "Z_in (Wave Impedance at d=" + d + " m) = " + formatComplex(txLine.getWaveImpedance(ZL, d));
                gui.setLoadResults(loadResults);
            }

        } catch (Exception ex) {
            gui.setBasicResults("Error: Invalid input. Please enter valid numbers.");
            gui.setLoadResults("Error: Invalid input for ZL or d.");
        }
    }

    private String formatComplex(Complex c) {
        if (Double.isNaN(c.getReal()) || Double.isNaN(c.getImaginary())) {
            return "NaN";
        }
        return String.format("%.6f + j%.6f", c.getReal(), c.getImaginary());
    }
}