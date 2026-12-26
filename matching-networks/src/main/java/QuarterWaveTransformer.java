import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.apache.commons.math3.complex.Complex;

import javax.swing.*;
import java.awt.*;

public class QuarterWaveTransformer {
    protected static final double EPSILON = 1e-6;  // For numerical stability
    protected final Complex Z0;
    protected  final Complex ZL;
    protected  final double f0;
    protected  final Complex Z1;

    public QuarterWaveTransformer(double Z0, double ZL, double f0) {
        this.Z0 = new Complex(Z0, 0);
        this.ZL = new Complex(ZL, 0);
        this.f0 = f0;
        this.Z1 = this.Z0.multiply(this.ZL).sqrt(); // Z₁ = √(Z₀·Z_L)
    }
    public Complex getCharacteristicImpedance() {
        return Z1;
    }

    public String getMatchingImpedanceString() {
        if (Math.abs(Z1.getImaginary()) < EPSILON) {
            return String.format("Z₁ = %.2f Ω", Z1.getReal());
        }
        return String.format("Z₁ = %.2f + j%.2f Ω", 
                           Z1.getReal(), Z1.getImaginary());
    }

    public double calculateSWR() {
    Complex Zin = calculateInputImpedance(f0);
    double gamma = Zin.subtract(Z0).divide(Zin.add(Z0)).abs();
    return (1 + gamma) / (1 - gamma);
}

public double getLengthEstimate() {
    return (3e8 / f0) / 4; // Physical length of quarter-wave transformer (meters)
}

    public Complex calculateInputImpedance(double f) {
        // Handle exact design frequency case
        if (Math.abs(f - f0) < EPSILON) {
            return Z0;  // Perfect match at f₀
        }

        double theta = (Math.PI/2) * (f/f0);
        Complex j = Complex.I;
        Complex tanTheta = new Complex(Math.tan(theta), 0);

        // Handle numerical instability near θ = π/2
        if (Math.abs(tanTheta.getReal()) > 1e6) {
            return Z0.add(Complex.ZERO);  // Limit case
        }

        Complex numerator = Z1.multiply(ZL.add(Z1.multiply(j.multiply(tanTheta))));
        Complex denominator = Z1.add(ZL.multiply(j.multiply(tanTheta)));
        
        return numerator.divide(denominator);
    }

    public ChartPanel generateImpedanceChart() {
        XYSeries realSeries = new XYSeries("Real(Z_in)");
        XYSeries imagSeries = new XYSeries("Imag(Z_in)");

        double fStart = 0.5 * f0;
        double fStop = 1.5 * f0;
        int steps = 500;  // Higher resolution

        for (int i = 0; i <= steps; i++) {
            double f = fStart + (fStop - fStart) * i / steps;
            Complex Zin = calculateInputImpedance(f);
            
            double freqGHz = f / 1e9;
            realSeries.add(freqGHz, sanitizeValue(Zin.getReal()));
            imagSeries.add(freqGHz, sanitizeValue(Zin.getImaginary()));
        }

        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(realSeries);
        dataset.addSeries(imagSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
            "Quarter-Wave Transformer Input Impedance",
            "Frequency (GHz)", 
            "Impedance (Ω)",
            dataset,
            PlotOrientation.VERTICAL,
            true, true, false
        );

        XYPlot plot = chart.getXYPlot();
        plot.getRenderer().setSeriesPaint(0, new Color(0, 0, 200));  // Blue
        plot.getRenderer().setSeriesPaint(1, new Color(200, 0, 0));  // Red

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(600, 400));
        return chartPanel;
    }

    private double sanitizeValue(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0;  // Filter invalid values
        }
        return Math.abs(value) < 1e-6 ? 0 : value;  // Round small values to zero
    }



}