import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.*;

public class LumpedSeriesFirst {
    private final double Z0;
    private final Complex ZL;
    private final double f0;
    private final XYSeries realSeries;
    private final XYSeries imagSeries;
    private final StringBuilder output;

    public LumpedSeriesFirst(double Z0, Complex ZL, double f0) {
        this.Z0 = Z0;
        this.ZL = ZL;
        this.f0 = f0;
        this.realSeries = new XYSeries("Real(Z_in)");
        this.imagSeries = new XYSeries("Imag(Z_in)");
        this.output = new StringBuilder();
        
        validateAndCalculate();
    }




    private void validateAndCalculate() {
        double RL = ZL.getReal();
        
        if (RL > Z0 || Z0 <= 0) {
            JOptionPane.showMessageDialog(null,
                "Series-first implies:\n- RL must be < Z0\n- Z0 must be > 0Ω", 
                "Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        generateImpedanceData();
    }

    private void generateImpedanceData() {
        double RL = ZL.getReal();
        double XL = ZL.getImaginary();
        
        output.append("Valid Solutions:\n");
        double sqrtTerm = Math.sqrt(RL * (Z0 - RL));
        double sqrtB = Math.sqrt((Z0 - RL)/RL);

        // Solution 1
        double X1 = sqrtTerm - XL;
        double B1 = sqrtB / Z0;
        String componentX1 = getComponent(X1, false);
        String componentB1 = getComponent(B1, true);

        // Solution 2
        double X2 = -sqrtTerm - XL;
        double B2 = -sqrtB / Z0;
        String componentX2 = getComponent(X2, false);
        String componentB2 = getComponent(B2, true);

        output.append(String.format("Solution 1:\nX = %.4f Ω (%s)\nB = %.4f S (%s)\n\n", X1, componentX1, B1, componentB1));
        output.append(String.format("Solution 2:\nX = %.4f Ω (%s)\nB = %.4f S (%s)\n\n", X2, componentX2, B2, componentB2));

        double startFreq = 0.5 * f0;
        double endFreq = 1.5 * f0;
        int steps = 100;

        for (int i = 0; i <= steps; i++) {
            double freq = startFreq + (endFreq - startFreq) * i / steps;
            Complex Zin = calculateInputImpedance(freq, X1, B1);
            
            realSeries.add(freq / 1e9, Zin.getReal());
            imagSeries.add(freq / 1e9, Zin.getImaginary());
        }
    }

    public double calculateSWR() {
        // Use first solution for scoring
        double sqrtTerm = Math.sqrt(ZL.getReal() * (Z0 - ZL.getReal()));
        double X = sqrtTerm - ZL.getImaginary();
        Complex Zin = calculateInputImpedance(f0, X, Math.sqrt((Z0 - ZL.getReal())/ZL.getReal()) / Z0);
        double gamma = (Zin.getReal() - Z0) / (Zin.getReal() + Z0);
        return (1 + Math.abs(gamma)) / (1 - Math.abs(gamma));
    }
    
    public double getComponentSizeEstimate() {
        // Return normalized size (example: magnitude of X)
        return Math.abs(ZL.getImaginary()) / (2 * Math.PI * f0);
    }

    private String getComponent(double value, boolean isSusceptance) {
        if (isSusceptance) {
            if (value > 0) {
                double C = value / (2 * Math.PI * f0);
                return String.format("C = %.4e F", C);
            } else {
                double L = -1 / (2 * Math.PI * f0 * value);
                return String.format("L = %.4e H", L);
            }
        } else {
            if (value > 0) {
                double L = value / (2 * Math.PI * f0);
                return String.format("L = %.4e H", L);
            } else {
                double C = -1 / (2 * Math.PI * f0 * value);
                return String.format("C = %.4e F", C);
            }
        }
    }

    private Complex calculateInputImpedance(double freq, double X, double B) {
        double omega = 2 * Math.PI * freq;
        Complex Z_series = new Complex(0, X * omega / (2 * Math.PI * f0)); // Scale by f0
        Complex Y_shunt = new Complex(0, B * omega / (2 * Math.PI * f0));
        Complex Z_seriesTotal = Z_series.add(ZL);
        Complex Z_shuntAdmittance = Y_shunt.reciprocal();
        Complex Z_total = Z_seriesTotal.add(Z_shuntAdmittance);
        return Z_total;
    }

    public String getOutput() {
        return output.toString();
    }

    public ChartPanel getChartPanel() {
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(realSeries);
        dataset.addSeries(imagSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
            "Lumped Series First Input Impedance",
            "Frequency (GHz)",
            "Impedance (Ω)",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        XYPlot plot = chart.getXYPlot();
        plot.setDomainPannable(true);
        plot.setRangePannable(true);

        return new ChartPanel(chart);
    }
}