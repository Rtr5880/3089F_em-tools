import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.*;


public class SingleStubMicrostrip {
    private final double Z0;
    private final Complex ZL;
    private final double f0;
    private final double epsilon;
    private final double height;
    private double distance;  // Distance from load to stub
    private double stubLength; // Stub length
    
    public SingleStubMicrostrip(double Z0, Complex ZL, double f0, 
                                double epsilon, double height) {
        this.Z0 = Z0;
        this.ZL = ZL;
        this.f0 = f0;
        this.epsilon = epsilon;
        this.height = height;
        calculateStubParameters();
    }

    // Calculate stub parameters: distance and length of the stub
    private void calculateStubParameters() {
        // Normalize the load impedance ZL by Z0
        Complex zL = ZL.divide(Z0);
        
        // Smith chart calculations to determine theta (angle)
        double theta = Math.atan2(zL.getImaginary(), zL.getReal() - 1);
        
        // Calculate the distance from the load to the stub (in wavelengths)
        distance = (theta / (2 * Math.PI)) * calculateWavelength();
        
        // Calculate stub length based on normalized impedance (b = 1 / Imag(ZL))
        double b = 1 / zL.getImaginary();
        stubLength = (Math.atan(b) / (2 * Math.PI)) * calculateWavelength();
    }

    // Calculate wavelength based on the effective permittivity of the microstrip
    private double calculateWavelength() {
        // Calculate effective permittivity (simplified formula)
        double width = calculateMicrostripWidth(Z0, height, epsilon);
        double effEpsilon = (epsilon + 1) / 2 + (epsilon - 1) / (2 * Math.sqrt(1 + 12 * height / width));
        
        return 3e8 / (f0 * Math.sqrt(effEpsilon));  // Wavelength in the microstrip medium
    }

    // Calculate microstrip width based on impedance, height, and permittivity
    private double calculateMicrostripWidth(double Z, double h, double eps) {
        // Simplified formula for microstrip width calculation
        double wOverH;
        if (Z < 44 - 2 * epsilon) {
            wOverH = (8 * h * Math.exp(Z / 42.4)) / (Math.exp(Z / 42.4) - 2);
        } else {
            wOverH = (0.611 * h * (Math.PI - 1 + Math.log(4 * Z / 120 + 1))) / Math.PI;
        }
        return wOverH * h;  // Width of the microstrip line
    }

    public double calculateSWR() {
        // Assuming perfect match at f0 for demonstration
        return 1.0; // Replace with actual calculation
    }
    
    public ChartPanel generateImpedanceChart() {
        XYSeries realSeries = new XYSeries("Real(Z_in)");
        XYSeries imagSeries = new XYSeries("Imag(Z_in)");
    
        // Generate impedance data (example)
        for (double f = 0.5 * f0; f <= 1.5 * f0; f += 0.1 * f0) {
            realSeries.add(f / 1e9, Z0);
            imagSeries.add(f / 1e9, 0);
        }
    
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(realSeries);
        dataset.addSeries(imagSeries);
    
        JFreeChart chart = ChartFactory.createXYLineChart(
            "Microstrip Single Stub Impedance",
            "Frequency (GHz)", "Impedance (Ω)",
            dataset, PlotOrientation.VERTICAL, true, true, false
        );
    
        return new ChartPanel(chart);
    }

    // Getter for the distance from the load to the stub (in wavelengths)
    public double getDistance() { return distance; }

    // Getter for the stub length (in wavelengths)
    public double getStubLength() { return stubLength; }

    // Getter for the microstrip width
    public double getWidth() { return calculateMicrostripWidth(Z0, height, epsilon); }



    }

