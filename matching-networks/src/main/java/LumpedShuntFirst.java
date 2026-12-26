import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class LumpedShuntFirst {
    private final double Z0;
    private final Complex ZL;
    private final double f0;
    private final XYSeries realSeries;
    private final XYSeries imagSeries;
    private final StringBuilder output;
    private final List<Solution> solutions = new ArrayList<>();

    // Inner class to store solution parameters
    private static class Solution {
        final double X;
        final double B;

        Solution(double X, double B) {
            this.X = X;
            this.B = B;
        }
    }

    public LumpedShuntFirst(double Z0, Complex ZL, double f0) {
        this.Z0 = Z0;
        this.ZL = ZL;
        this.f0 = f0;
        this.realSeries = new XYSeries("Real(Z_in)");
        this.imagSeries = new XYSeries("Imag(Z_in)");
        this.output = new StringBuilder();
        
        validateAndCalculate();
    }

    private void validateAndCalculate() {
        if (Z0 <= 0) {
            JOptionPane.showMessageDialog(null,
                "Z0 must be > 0Ω", 
                "Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        generateImpedanceData();
    }

    private void generateImpedanceData() {
        double RL = ZL.getReal();
        double XL = ZL.getImaginary();
        
        double sqrtTerm2Arg = Math.pow(RL, 2) + Math.pow(XL, 2) - Z0 * RL;
        if (sqrtTerm2Arg < 0) {
            output.append("No valid solutions exist for the given ZL (RL² + XL² < Z0*RL).\n");
            return;
        }
        
        output.append("Valid Solutions:\n");
        double sqrtTerm = Math.sqrt(RL / Z0);
        double sqrtTerm2 = Math.sqrt(sqrtTerm2Arg);
        
        double denominator = Math.pow(RL, 2) + Math.pow(XL, 2);
        double B1 = (XL + sqrtTerm * sqrtTerm2) / denominator;
        double B2 = (XL - sqrtTerm * sqrtTerm2) / denominator;

        double ZLsquared = Math.pow(RL, 2) + Math.pow(XL, 2);
        double X1 = (Z0 / RL) * (B1 * ZLsquared - XL);
        double X2 = (Z0 / RL) * (B2 * ZLsquared - XL);

        // Store valid solutions
        solutions.add(new Solution(X1, B1));
        solutions.add(new Solution(X2, B2));

        String componentB1 = getComponent(B1, true);
        String componentB2 = getComponent(B2, true);
        String componentX1 = getComponent(X1, false);
        String componentX2 = getComponent(X2, false);

        output.append(String.format("Solution 1:\nX = %.4f Ω (%s)\nB = %.4f S (%s)\n\n", 
            X1, componentX1, B1, componentB1));
        output.append(String.format("Solution 2:\nX = %.4f Ω (%s)\nB = %.4f S (%s)\n\n", 
            X2, componentX2, B2, componentB2));

        // Generate frequency response data using first solution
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
        if (solutions.isEmpty()) {
            return Double.MAX_VALUE;
        }
        
        Solution firstSolution = solutions.get(0);
        Complex Zin = calculateInputImpedance(f0, firstSolution.X, firstSolution.B);
        
        // Handle division by zero case
        if (Math.abs(Zin.getReal() + Z0) < 1e-12) {
            return Double.MAX_VALUE;
        }
        
        double gamma = (Zin.getReal() - Z0) / (Zin.getReal() + Z0);
        return (1 + Math.abs(gamma)) / (1 - Math.abs(gamma));
    }

    public double getComponentSizeEstimate() {
        return solutions.isEmpty() ? Double.MAX_VALUE : 
            Math.abs(solutions.get(0).X) / (2 * Math.PI * f0);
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
        Complex Z_shunt = new Complex(0, X * omega / (2 * Math.PI * f0));
        Complex Y_series = new Complex(0, B * omega / (2 * Math.PI * f0));
        Complex Z_parallel = Z_shunt.add(ZL).reciprocal();
        return Z_parallel.add(Y_series).reciprocal();
    }

    public String getOutput() {
        return output.toString();
    }

    public ChartPanel getChartPanel() {
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(realSeries);
        dataset.addSeries(imagSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
            "Lumped Shunt First Input Impedance",
            "Frequency (GHz)",
            "Impedance (Ω)",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        XYPlot plot = chart.getXYPlot();
        plot.getRenderer().setSeriesPaint(0, Color.BLUE);
        plot.getRenderer().setSeriesPaint(1, Color.RED);
        plot.setDomainPannable(true);
        plot.setRangePannable(true);

        return new ChartPanel(chart);
    }
}