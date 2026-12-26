import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.*;
import java.util.List;
import org.jfree.chart.ChartPanel;
import org.apache.commons.math3.complex.Complex;
import javax.swing.*;
import java.awt.*;

public class MatchingWizardListener implements ActionListener {
    private MatchingWizardGUI gui;

    // Scoring configuration
    private static final double SWR_WEIGHT = 0.4;
    private static final double BANDWIDTH_WEIGHT = 0.3;
    private static final double COMPONENT_SIZE_WEIGHT = 0.3;
    private static final double REFERENCE_BANDWIDTH_FRACTION = 0.1;

    public MatchingWizardListener(MatchingWizardGUI gui) {
        this.gui = gui;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        try {
            // Parse inputs
            double Z0 = Double.parseDouble(gui.getZ0Input());
            double RL = Double.parseDouble(gui.getRLInput());
            double XL = Double.parseDouble(gui.getXLInput());
            double f0 = Double.parseDouble(gui.getF0Input());
            double epsilon = Double.parseDouble(gui.getEpsilonInput());
            double height = Double.parseDouble(gui.getHeightInput());
            Complex ZL = new Complex(RL, XL);

            List<MatchingNetworkResult> results = new ArrayList<>();

            // 1. Traditional Networks
            if (Math.abs(XL) < 1e-6) { // Purely real load
                QuarterWaveTransformer qwt = new QuarterWaveTransformer(Z0, RL, f0);
                results.add(new MatchingNetworkResult(
                    "Quarter Wave Transformer",
                    qwt.calculateSWR(),
                    0.2 * f0,
                    qwt.getLengthEstimate(),
                    qwt.getMatchingImpedanceString()
                ));
                showChart(qwt.generateImpedanceChart());
            }

            LumpedShuntFirst shunt = new LumpedShuntFirst(Z0, ZL, f0);
            results.add(new MatchingNetworkResult(
                "Lumped Shunt First",
                shunt.calculateSWR(),
                0.4 * f0,
                shunt.getComponentSizeEstimate(),
                shunt.getOutput()
            ));
            showChart(shunt.getChartPanel());

            LumpedSeriesFirst series = new LumpedSeriesFirst(Z0, ZL, f0);
            results.add(new MatchingNetworkResult(
                "Lumped Series First",
                series.calculateSWR(),
                0.4 * f0,
                series.getComponentSizeEstimate(),
                series.getOutput()
            ));
            showChart(series.getChartPanel());

            SingleStub stub = new SingleStub(Z0, ZL, f0);
            if (stub.calculate()) {
                results.add(new MatchingNetworkResult(
                    "Single Stub Matching",
                    stub.calculateSWR(),
                    0.3 * f0,
                    stub.getStubLengthEstimate(),
                    stub.getSolutionText()
                ));
                showChart(stub.getImpedanceChart(true, 0, 1));
            }

            // 2. Microstrip Networks
            SingleStubMicrostrip stubMicrostrip = new SingleStubMicrostrip(Z0, ZL, f0, epsilon, height);
            results.add(new MatchingNetworkResult(
                "Microstrip Single Stub",
                stubMicrostrip.calculateSWR(),
                0.3 * f0,
                stubMicrostrip.getStubLength(),
                String.format("Stub Distance: %.4f m\nStub Length: %.4f m",
                    stubMicrostrip.getDistance(), stubMicrostrip.getStubLength())
            ));
            showChart(stubMicrostrip.generateImpedanceChart());

            if (Math.abs(XL) < 1e-6) { // Purely real load
                QuarterWaveTransformerMicrostrip qwtMicrostrip = 
                    new QuarterWaveTransformerMicrostrip(Z0, RL, f0, epsilon, height);
                results.add(new MatchingNetworkResult(
                    "Microstrip QWT",
                    qwtMicrostrip.calculateSWR(),
                    0.2 * f0,
                    qwtMicrostrip.getLength(),
                    String.format("Width: %.4f m\nLength: %.4f m",
                        qwtMicrostrip.getWidth(), qwtMicrostrip.getLength())
                ));
                showChart(qwtMicrostrip.generateImpedanceChart());
            }

            // Score results
            double referenceBandwidth = REFERENCE_BANDWIDTH_FRACTION * f0;
            MatchingNetworkResult best = results.stream()
    .max(Comparator.comparingDouble(r -> calculateScore(r, referenceBandwidth)))
    .orElse(null);


            // Build output
            StringBuilder output = new StringBuilder();
            for (MatchingNetworkResult r : results) {
                output.append("Method: ").append(r.name).append("\n")
                      .append("SWR: ").append(String.format("%.2f", r.swr)).append("\n")
                      .append("Bandwidth: ").append(String.format("%.2f MHz", r.bandwidth / 1e6)).append("\n")
                      .append("Component Size: ").append(String.format("%.3f", r.size)).append("\n")
                      .append("Details:\n").append(r.resultText).append("\n----------------------------------\n");
            }

            if (best != null) {
                output.append("\nBest Method: ").append(best.name).append(" (Score: ")
                      .append(String.format("%.2f", calculateScore(best, referenceBandwidth))).append(")");
            }

            gui.displayResults(output.toString());

        } catch (NumberFormatException ex) {
            gui.displayResults("Error: Invalid input format.");
        } catch (Exception ex) {
            gui.displayResults("Error: " + ex.getMessage());
        }
    }

    private double calculateScore(MatchingNetworkResult result, double referenceBandwidth) {

        if (Double.isNaN(result.swr) || Double.isInfinite(result.swr) ||
        Double.isNaN(result.bandwidth) || Double.isInfinite(result.bandwidth) ||
        Double.isNaN(result.size) || Double.isInfinite(result.size)) {
        return Double.NEGATIVE_INFINITY;
    }

        double swrScore = 1 - Math.min((result.swr - 1) / (2.0 - 1), 1.0);
        double bwScore = Math.min(result.bandwidth / referenceBandwidth, 1.0);
        double sizeScore = 1 - Math.min(result.size / 0.001, 1.0);
        return SWR_WEIGHT * swrScore + BANDWIDTH_WEIGHT * bwScore + COMPONENT_SIZE_WEIGHT * sizeScore;
    }

    private void showChart(ChartPanel chartPanel) {
        JFrame chartFrame = new JFrame(chartPanel.getChart().getTitle().getText());
        chartFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        chartFrame.add(chartPanel);
        chartFrame.pack();
        chartFrame.setVisible(true);
    }

    private static class MatchingNetworkResult {
        String name;
        double swr;
        double bandwidth;
        double size;
        String resultText;

        MatchingNetworkResult(String name, double swr, double bandwidth, double size, String resultText) {
            this.name = name;
            this.swr = swr;
            this.bandwidth = bandwidth;
            this.size = size;
            this.resultText = resultText;
        }
    }
}