import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import java.awt.BasicStroke;
import java.awt.Color;

/** Builds the input impedance and SWR graphs for one solution. */
public final class ChartFactoryUtils {
    private static final int STEPS = 500;
    private static final Color BLUE = new Color(0, 90, 170), RED = new Color(200, 50, 40);

    private ChartFactoryUtils() { }

    public static JFreeChart impedanceChart(MatchingSolution s) {
        XYSeries real = new XYSeries("Real(Zin)"), imaginary = new XYSeries("Imag(Zin)");
        for (int i = 0; i <= STEPS; i++) {
            double f = s.getF0() * (0.5 + (double) i / STEPS);
            Complex zin = s.inputImpedance(f);
            real.add(f / 1e6, zin.getReal());
            imaginary.add(f / 1e6, zin.getImaginary());
        }
        XYSeriesCollection data = new XYSeriesCollection();
        data.addSeries(real);
        data.addSeries(imaginary);
        JFreeChart chart = ChartFactory.createXYLineChart("Input impedance: " + s.getName(),
            "Frequency (MHz)", "Impedance (Ω)", data, PlotOrientation.VERTICAL, true, true, false);
        style(chart, s);
        chart.getXYPlot().addRangeMarker(marker(s.getZ0()));
        return chart;
    }

    public static JFreeChart swrChart(MatchingSolution s) {
        XYSeries swr = new XYSeries("SWR");
        for (int i = 0; i <= STEPS; i++) {
            double f = s.getF0() * (0.5 + (double) i / STEPS);
            swr.add(f / 1e6, Math.min(s.swr(f), 100));
        }
        JFreeChart chart = ChartFactory.createXYLineChart("SWR: " + s.getName(),
            "Frequency (MHz)", "SWR", new XYSeriesCollection(swr), PlotOrientation.VERTICAL, false, true, false);
        style(chart, s);
        chart.getXYPlot().getRangeAxis().setRange(1, 6);
        chart.getXYPlot().addRangeMarker(marker(MatchingSolution.SWR_LIMIT));
        return chart;
    }

    private static void style(JFreeChart chart, MatchingSolution s) {
        chart.setBackgroundPaint(Color.WHITE);
        chart.getTitle().setFont(chart.getTitle().getFont().deriveFont(15f));
        XYPlot plot = chart.getXYPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
        plot.addDomainMarker(marker(s.getF0() / 1e6));
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer(true, false);
        renderer.setSeriesPaint(0, BLUE);
        renderer.setSeriesPaint(1, RED);
        renderer.setBaseStroke(new BasicStroke(2f));
        renderer.setAutoPopulateSeriesStroke(false);
        plot.setRenderer(renderer);
    }

    private static ValueMarker marker(double value) {
        return new ValueMarker(value, Color.GRAY,
            new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] {5f, 4f}, 0f));
    }
}
