import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.data.xy.*;
import javax.swing.*;
import java.awt.Color;
import java.util.*;

public class SingleStub {
    private final double Z0;
    private final Complex ZL;
    private final double f0;
    private final List<Solution> solutions = new ArrayList<>();
    private String lastError;
    private StringBuilder solutionOutput;

    public static class Solution {
        public final double t, B, d_lambda;
        public final double loc_lambda_1, loc_lambda_2;
        public final double lsc_lambda_1, lsc_lambda_2;

        public Solution(double t, double B, double d, double loc1, double loc2, double lsc1, double lsc2) {
            this.t = t;
            this.B = B;
            this.d_lambda = normalize(d);
            this.loc_lambda_1 = normalize(loc1);
            this.loc_lambda_2 = normalize(loc2);
            this.lsc_lambda_1 = normalize(lsc1);
            this.lsc_lambda_2 = normalize(lsc2);
        }

        private static double normalize(double val) {
            return ((val % 0.5) + 0.5) % 0.5;
        }
    }

    public SingleStub(double Z0, Complex ZL, double f0) {
        this.Z0 = Z0;
        this.ZL = ZL;
        this.f0 = f0;
        this.solutionOutput = new StringBuilder();
    }

    public boolean calculate() {
        solutions.clear();
        solutionOutput.setLength(0);

        try {
            double RL = ZL.getReal();
            double XL = ZL.getImaginary();

            if (RL <= 0) throw new Exception("Load resistance must be positive");

            double[] tSolutions = calculateTSolutions(RL, XL);
            for (int i = 0; i < tSolutions.length; i++) {
                Solution sol = processSolution(tSolutions[i], RL, XL);
                if (sol != null) {
                    solutions.add(sol);
                    appendSolutionOutput(i + 1, sol);
                }
            }
            return !solutions.isEmpty();

        } catch (Exception e) {
            lastError = e.getMessage();
            return false;
        }
    }

    private void appendSolutionOutput(int num, Solution sol) {
        solutionOutput.append(String.format("Solution %d:%n", num));
        solutionOutput.append(String.format("  t = %.4f%n", sol.t));
        solutionOutput.append(String.format("  B = %.4f S%n", sol.B));
        solutionOutput.append(String.format("  d/λ = %.4f%n", sol.d_lambda));
        solutionOutput.append(String.format("  loc/λ = %.4f%n", sol.loc_lambda_1));
        solutionOutput.append(String.format("  lsc/λ = %.4f%n", sol.lsc_lambda_1));
    }

    private double[] calculateTSolutions(double RL, double XL) {
        double a = Z0 * (RL - Z0);
        double b = -2 * XL * Z0;
        double c = RL * Z0 - RL * RL - XL * XL;

        double disc = b * b - 4 * a * c;
        if (disc < 0) return new double[0];

        double sqrtDisc = Math.sqrt(disc);
        return new double[] {
            (-b + sqrtDisc) / (2 * a),
            (-b - sqrtDisc) / (2 * a)
        };
    }

    public double calculateSWR() {
        if (solutions.isEmpty()) return Double.MAX_VALUE;
        Solution firstSolution = solutions.get(0);
        Complex Zin = calculateInputImpedance(f0, firstSolution, true, 1);
        double gamma = (Zin.getReal() - Z0) / (Zin.getReal() + Z0);
        return (1 + Math.abs(gamma)) / (1 - Math.abs(gamma));
    }
    
    public double getStubLengthEstimate() {
        return solutions.isEmpty() ? 0 : solutions.get(0).d_lambda * (3e8 / f0);
    }

    private Solution processSolution(double t, double RL, double XL) {
        double angle = Math.atan(t);
        double d = (t >= 0) ? angle / (2 * Math.PI) : (Math.PI + angle) / (2 * Math.PI);

        double numerator = RL * RL * t - (Z0 - XL * t) * (XL + Z0 * t);
        double denominator = Z0 * (RL * RL + Math.pow(XL + Z0 * t, 2));
        double B = numerator / denominator;
        double Y0 = 1 / Z0;

        double loc1 = (1 / (2 * Math.PI)) * Math.atan(-B / Y0);
        double loc2 = -(1 / (2 * Math.PI)) * Math.atan(B / Y0);

        double lsc1 = (1 / (2 * Math.PI)) * Math.atan(Y0 / B);
        double lsc2 = (1 / (2 * Math.PI)) * Math.atan(Y0 / -B);

        return new Solution(t, B, d, loc1, loc2, lsc1, lsc2);
    }

    public ChartPanel getImpedanceChart(boolean useOpenStub, int solutionIndex, int stubOption) {
        Solution sol = solutions.get(solutionIndex);
        XYSeries realSeries = new XYSeries(String.format("Real (d=%.3fλ, %s)", sol.d_lambda, useOpenStub ? "Open" : "Short"));
        XYSeries imagSeries = new XYSeries(String.format("Imag (d=%.3fλ, %s)", sol.d_lambda, useOpenStub ? "Open" : "Short"));

        double startFreq = 0.5 * f0;
        double stopFreq = 1.5 * f0;
        double step = (stopFreq - startFreq) / 100;

        for (double f = startFreq; f <= stopFreq; f += step) {
            Complex Zin = calculateInputImpedance(f, sol, useOpenStub, stubOption);
            realSeries.add(f / 1e9, Zin.getReal());
            imagSeries.add(f / 1e9, Zin.getImaginary());
        }

        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(realSeries);
        dataset.addSeries(imagSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
            "Single Stub Input Impedance",
            "Frequency (GHz)", "Impedance (Ω)",
            dataset, PlotOrientation.VERTICAL, true, true, false
        );

        XYPlot plot = chart.getXYPlot();
        for (int i = 0; i < dataset.getSeriesCount(); i++) {
            plot.getRenderer().setSeriesPaint(i, i % 2 == 0 ? Color.BLUE : Color.RED);
        }

        return new ChartPanel(chart);
    }

    private Complex calculateInputImpedance(double freq, Solution sol, boolean useOpen, int stubOption) {
        double lambda0 = 3e8 / f0;
        double d_phys = sol.d_lambda * lambda0;
        double beta = 2 * Math.PI * freq / 3e8;

        double t_d = Math.tan(beta * d_phys);
        Complex Z_d = ZL.add(new Complex(0, Z0 * t_d))
                        .divide(new Complex(Z0, 0).add(ZL.multiply(new Complex(0, t_d))))
                        .multiply(Z0);

        double stub_lambda = useOpen ?
            (stubOption == 1 ? sol.loc_lambda_1 : sol.loc_lambda_2) :
            (stubOption == 1 ? sol.lsc_lambda_1 : sol.lsc_lambda_2);
        double l_phys = stub_lambda * lambda0;
        double t_l = Math.tan(beta * l_phys);
        if (Math.abs(t_l) < 1e-12) t_l = Math.copySign(1e-12, t_l);

        Complex Z_stub = useOpen ?
            new Complex(0, -Z0 / t_l) :
            new Complex(0, Z0 * t_l);

        return Z_d.reciprocal().add(Z_stub.reciprocal()).reciprocal();
    }

    public String getSolutionText() {
        return solutions.isEmpty() ? "No solutions found" : solutionOutput.toString();
    }

    public List<Solution> getSolutions() {
        return solutions;
    }

    public String getLastError() {
        return lastError;
    }

}
