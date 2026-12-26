import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.*;

public class QuarterWaveTransformerMicrostrip extends QuarterWaveTransformer {
    private final double epsilon;  // Substrate permittivity
    private final double height;   // Substrate height (m)
    private final double width;    // Microstrip width (m)
    private final double length;   // Physical length (m)

    public QuarterWaveTransformerMicrostrip(double Z0, double ZL, double f0, 
                                            double epsilon, double height) {
        super(Z0, ZL, f0);
        this.epsilon = epsilon;
        this.height = height;
        this.width = calculateMicrostripWidth(Z0, height, epsilon);  // Fix to use Z0 for width calculation
        this.length = calculatePhysicalLength(f0, epsilon);  // Calculate physical length for the quarter-wave transformer
    }

    // Microstrip width calculation based on impedance and substrate properties
    private double calculateMicrostripWidth(double Z, double h, double eps) {
        double wOverH;
        if (Z < 44 - 2 * eps) {
            // For Z < 44, use approximation for narrow lines
            wOverH = (8 * h * Math.exp(Z / 42.4)) / (Math.exp(Z / 42.4) - 2);
        } else {
            // For Z >= 44, use approximation for wider lines
            wOverH = (0.611 * h * (Math.PI - 1 + Math.log(4 * Z / 120 + 1))) / Math.PI;
        }
        return wOverH * h;  // Width of the microstrip line
    }

    // Calculate the physical length of the microstrip line for the quarter-wave transformer
    private double calculatePhysicalLength(double f0, double epsilon) {
        // Calculate effective permittivity (approximated for microstrip)
        double effEpsilon = getEffectiveEpsilon();

        // Calculate wavelength in microstrip line
        double c = 3e8;  // Speed of light in m/s
        double lambda = c / (f0 * Math.sqrt(effEpsilon));  // Wavelength in microstrip medium

        return lambda / 4;  // Quarter wavelength
    }

    // Method to generate the impedance chart using JFreeChart
    @Override
    public ChartPanel generateImpedanceChart() {
        XYSeries realSeries = new XYSeries("Real(Z_in)");
        XYSeries imagSeries = new XYSeries("Imag(Z_in)");

        // Generate data using microstrip parameters
        double effEpsilon = getEffectiveEpsilon();
        for (double f = 0.5 * f0; f <= 1.5 * f0; f += 0.1 * f0) {
            double lambda = 3e8 / (f * Math.sqrt(effEpsilon));
            realSeries.add(f / 1e9, Z0.getReal());  // Add real part (Z0) for the impedance
            imagSeries.add(f / 1e9, 0);   // Imaginary part remains 0
        }

        // Create a dataset and chart
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(realSeries);
        dataset.addSeries(imagSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
            "Microstrip QWT Impedance",
            "Frequency (GHz)", "Impedance (Ω)",
            dataset, PlotOrientation.VERTICAL, true, true, false
        );

        return new ChartPanel(chart);  // Return the chart panel for display
    }

    // Getter for microstrip width
    public double getWidth() { return width; }

    // Getter for microstrip length
    public double getLength() { return length; }

    // Calculate and return the effective permittivity of the substrate
    public double getEffectiveEpsilon() {
        return (epsilon + 1) / 2 + (epsilon - 1) / (2 * Math.sqrt(1 + 12 * height / width));
    }

    
}
