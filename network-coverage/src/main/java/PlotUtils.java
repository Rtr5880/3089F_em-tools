import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartFrame;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import java.awt.Color;
import java.util.List;

public class PlotUtils {

    /**
     * Plots the transmit antenna's normalised radiation pattern
     */
    public static void plotAntennaPattern(RadiationPattern pattern) {
        // Prepare data series
        XYSeries series = new XYSeries("Normalised Radiation Pattern");
        List<Double> angles = pattern.getThetaVPol();       // assume these getters exist
        List<Double> values = pattern.getFVPol();
        for (int i = 0; i < angles.size(); i++) {
            series.add(angles.get(i), values.get(i));
        }
        XYSeriesCollection dataset = new XYSeriesCollection(series);

        // Create chart
        JFreeChart chart = ChartFactory.createXYLineChart(
            "Antenna Radiation Pattern",  // chart title
            "Angle (°)",                  // x axis label
            "Normalized F(θ)",            // y axis label
            dataset,                        // data
            PlotOrientation.VERTICAL,
            false,                          // include legend
            true,                           // tooltips
            false                           // urls
        );

        // Display chart
        ChartFrame frame = new ChartFrame("Radiation Pattern", chart);
        frame.pack();
        frame.setVisible(true);
    }

    /**
     * Plots the ground profile and the direct/reflected paths.
     * reflectionPoints: list of {x, z} coordinates
     */
    /**
 * Plots the ground profile and the direct/reflected paths.
 * Each reflection path is a sequence of {x, z} pairs.
 */
public static void plotGroundProfileWithPaths(
    Geometry geometry,
    double txX, double txZ,
    double rxX, double rxZ,
    List<List<double[]>> reflectionPaths
) {
    // Ground profile
    XYSeries groundSeries = new XYSeries("Ground Profile");
    List<Double> xList = geometry.getXList();
    List<Double> zList = geometry.getZList();
    for (int i = 0; i < xList.size(); i++) {
        groundSeries.add(xList.get(i), zList.get(i));
    }

    // Direct path (line from TX to RX)
    XYSeries directSeries = new XYSeries("Direct Path");
    directSeries.add(txX, txZ);
    directSeries.add(rxX, rxZ);

    // Create dataset and add ground & direct
    XYSeriesCollection dataset = new XYSeriesCollection();
    dataset.addSeries(groundSeries);
    dataset.addSeries(directSeries);

    // Add reflection paths
    int pathIndex = 1;
    for (List<double[]> path : reflectionPaths) {
        XYSeries pathSeries = new XYSeries("Reflected Path " + pathIndex);
        // Always start at TX
        pathSeries.add(txX, txZ);
        // Plot the intermediate reflection points
        for (double[] p : path) {
            pathSeries.add(p[0], p[1]);
        }
        // End at RX
        pathSeries.add(rxX, rxZ);
        dataset.addSeries(pathSeries);
        pathIndex++;
    }

    // Create chart
    JFreeChart chart = ChartFactory.createXYLineChart(
        "Ground Profile and Ray Paths",
        "X (m)",
        "Z (m)",
        dataset,
        PlotOrientation.VERTICAL,
        true,
        true,
        false
    );

    // Set colors for clarity
    chart.getXYPlot().getRenderer().setSeriesPaint(0, Color.DARK_GRAY); // Ground
    chart.getXYPlot().getRenderer().setSeriesPaint(1, Color.BLUE);      // Direct
    for (int i = 2; i < dataset.getSeriesCount(); i++) {
        chart.getXYPlot().getRenderer().setSeriesPaint(i, Color.RED);
    }

    // Display chart
    ChartFrame frame = new ChartFrame("Terrain & Paths", chart);
    frame.pack();
    frame.setVisible(true);
}
}
