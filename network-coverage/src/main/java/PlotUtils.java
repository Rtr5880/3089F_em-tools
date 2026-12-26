import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

public class PlotUtils {
    private static final Color GROUND = new Color(110, 80, 50), DIRECT = new Color(0, 90, 170);
    private static final Color[] BOUNCES = {
        new Color(200, 50, 40), new Color(230, 140, 20), new Color(130, 60, 160) // 1, 2 and 3 reflections
    };

    /** The normalised radiation pattern. */
    public static JFreeChart antennaPattern(RadiationPattern pattern) {
        XYSeries series = new XYSeries("F(θ)");
        for (int i = 0; i < pattern.getTheta().size(); i++) series.add(pattern.getTheta().get(i), pattern.getF().get(i));
        JFreeChart chart = lineChart("Antenna radiation pattern",
            "θ (degrees), from the " + pattern.getAngleReference().toString().toLowerCase(), "Normalised power F(θ)",
            new XYSeriesCollection(series), false);
        renderer(chart).setSeriesPaint(0, DIRECT);
        return chart;
    }

    /** The ground, and the direct and reflected paths. Results can be null to show only the ground and antenna. */
    public static JFreeChart groundAndPaths(Geometry geometry, FieldResults results) {
        XYSeriesCollection data = new XYSeriesCollection();
        XYSeries ground = new XYSeries("Ground");
        for (int i = 0; i < geometry.getXList().size(); i++) ground.add(geometry.getXList().get(i), geometry.getZList().get(i));
        data.addSeries(ground);
        XYSeries antenna = new XYSeries("Transmitter");
        antenna.add(geometry.getAntennaX(), geometry.getAntennaZ());
        data.addSeries(antenna);

        if (results != null) {
            if (results.getDirectPath() != null) data.addSeries(pathSeries("Direct path", results.getDirectPath()));
            for (int i = 0; i < results.getPaths().size(); i++) {
                data.addSeries(pathSeries("Reflected path " + (i + 1), results.getPaths().get(i)));
            }
        }
        JFreeChart chart = lineChart("Ground profile and signal paths", "x (m)", "z (m)", data,
            results == null || results.getPaths().size() <= 8);

        XYLineAndShapeRenderer renderer = renderer(chart);
        renderer.setSeriesPaint(0, GROUND);
        renderer.setSeriesStroke(0, new BasicStroke(3f));
        renderer.setSeriesPaint(1, Color.BLACK);
        renderer.setSeriesShapesVisible(1, true);
        renderer.setSeriesShape(1, new Rectangle2D.Double(-5, -5, 10, 10));
        int series = 2;
        if (results != null) {
            if (results.getDirectPath() != null) renderer.setSeriesPaint(series++, DIRECT);
            for (RayPath path : results.getPaths()) {
                renderer.setSeriesPaint(series, BOUNCES[Math.min(path.getBounces(), BOUNCES.length) - 1]);
                renderer.setSeriesShapesVisible(series, true);
                renderer.setSeriesShape(series++, new Ellipse2D.Double(-4, -4, 8, 8));
            }
        }
        return chart;
    }

    /** Two cycles of the total E-field. */
    public static JFreeChart timeDomain(FieldResults results) {
        ComplexVector e = results.getTotal().getEField();
        Phasor[] parts = {e.x, e.y, e.z};
        String[] names = {"Ex(t)", "Ey(t)", "Ez(t)"};
        double period = 1 / results.getFrequency();
        XYSeriesCollection data = new XYSeriesCollection();
        for (int k = 0; k < 3; k++) {
            XYSeries series = new XYSeries(names[k]);
            for (int i = 0; i <= 400; i++) {
                double t = 2 * period * i / 400;
                series.add(t * 1e9, parts[k].getMagnitude()
                    * Math.cos(2 * Math.PI * results.getFrequency() * t + parts[k].getPhaseRad()));
            }
            data.addSeries(series);
        }
        JFreeChart chart = lineChart("Total E-field at the receiver", "Time (ns)", "E (V/m)", data, true);
        Color[] colours = {DIRECT, new Color(30, 140, 70), new Color(200, 50, 40)};
        for (int k = 0; k < 3; k++) renderer(chart).setSeriesPaint(k, colours[k]);
        return chart;
    }

    private static XYSeries pathSeries(String name, RayPath path) {
        // Not sorted by x, because a path can double back on itself
        XYSeries series = new XYSeries(name, false, true);
        List<double[]> points = path.getPoints();
        for (double[] p : points) series.add(p[0], p[1]);
        return series;
    }

    private static JFreeChart lineChart(String title, String x, String y, XYSeriesCollection data, boolean legend) {
        JFreeChart chart = ChartFactory.createXYLineChart(title, x, y, data, PlotOrientation.VERTICAL, legend, true, false);
        chart.setBackgroundPaint(Color.WHITE);
        XYPlot plot = chart.getXYPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer(true, false);
        renderer.setBaseStroke(new BasicStroke(2f));
        renderer.setAutoPopulateSeriesStroke(false);
        plot.setRenderer(renderer);
        return chart;
    }

    private static XYLineAndShapeRenderer renderer(JFreeChart chart) {
        return (XYLineAndShapeRenderer) chart.getXYPlot().getRenderer();
    }
}
