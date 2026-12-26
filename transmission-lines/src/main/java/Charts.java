import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.jfree.ui.RectangleInsets;
import java.awt.BasicStroke;
import java.awt.Color;

/** Builds the graphs. Voltages are for a forward wave with an amplitude of 1 V at the load. */
public final class Charts {
    private static final int POINTS = 600;
    private static final Color BLUE = new Color(0, 90, 170), RED = new Color(200, 50, 40), GREY = new Color(60, 60, 60);

    /** What can be plotted against frequency. */
    public enum Property {
        INPUT_IMPEDANCE("Input impedance Zin", "Zin (Ω)", "Real part", "Imaginary part"),
        REFLECTION("Reflection coefficient |Γ|", "|Γ|", "|Γ|"),
        VSWR("VSWR (up to 20)", "VSWR", "VSWR"),
        CHARACTERISTIC_IMPEDANCE("Characteristic impedance Z0", "Z0 (Ω)", "Real part", "Imaginary part"),
        ATTENUATION("Attenuation", "Loss (dB/m)", "Loss"),
        WAVELENGTH("Wavelength", "λ (m)", "λ");

        private final String label, axis;
        private final String[] series;

        Property(String label, String axis, String... series) {
            this.label = label;
            this.axis = axis;
            this.series = series;
        }

        double[] valuesAt(TxLineCalculator line, Load load, double length, double f) {
            switch (this) {
                case INPUT_IMPEDANCE: return parts(line.getInputImpedance(load, length, f));
                case REFLECTION: return new double[] {line.getReflectionCoefficient(load, f).abs()};
                case VSWR: return new double[] {Math.min(20, line.getVSWR(load, f))};
                case CHARACTERISTIC_IMPEDANCE: return parts(line.getCharacteristicImpedance(f));
                case ATTENUATION: return new double[] {20 / Math.log(10) * line.getPropagationConstant(f).getReal()};
                default: return new double[] {line.getWavelength(f)};
            }
        }

        private static double[] parts(Complex c) {
            return c.isInfinite() ? new double[] {Double.NaN, Double.NaN} : new double[] {c.getReal(), c.getImaginary()};
        }

        @Override
        public String toString() { return label; }
    }

    private Charts() { }

    /** Forward, reflected and total wave along the line at one moment. Phase goes from 0 to 2π over one cycle. */
    public static XYSeriesCollection waves(TxLineCalculator line, Load load, double length, double f, double phase, boolean current) {
        XYSeries forward = new XYSeries("Forward wave"), reflected = new XYSeries("Reflected wave"), total = new XYSeries("Total");
        Complex rotation = new Complex(0, phase).exp();
        Complex scale = current ? line.getCharacteristicImpedance(f).reciprocal().multiply(1000) : Complex.ONE; // mA or V
        for (int i = 0; i <= POINTS; i++) {
            double z = -length + length * i / POINTS;
            double a = line.getForwardVoltage(z, f).multiply(scale).multiply(rotation).getReal();
            double b = line.getReflectedVoltage(load, z, f).multiply(scale).multiply(rotation).getReal() * (current ? -1 : 1);
            forward.add(z, a, false);
            reflected.add(z, b, false);
            total.add(z, a + b, false);
        }
        XYSeriesCollection data = new XYSeriesCollection();
        data.addSeries(forward);
        data.addSeries(reflected);
        data.addSeries(total);
        return data;
    }

    public static JFreeChart waveChart(TxLineCalculator line, Load load, double length, double f, boolean current) {
        JFreeChart chart = chart((current ? "Current" : "Voltage") + " waves on the line",
            "Position z (m), with the load at 0", current ? "Current (mA)" : "Voltage (V)",
            waves(line, load, length, f, 0, current), BLUE, RED, GREY);
        // Keep the scale fixed, so that it doesn't jump around during the animation
        double largest = 0;
        for (int i = 0; i <= POINTS; i++) {
            double z = -length + length * i / POINTS;
            double sum = line.getForwardVoltage(z, f).abs() + line.getReflectedVoltage(load, z, f).abs();
            largest = Math.max(largest, sum);
        }
        if (current) largest *= 1000 / line.getCharacteristicImpedance(f).abs();
        chart.getXYPlot().getRangeAxis().setRange(-1.05 * largest, 1.05 * largest);
        chart.getXYPlot().getDomainAxis().setRange(-length, 0);
        return chart;
    }

    /** Size of the total voltage and current along the line. */
    public static JFreeChart standingWave(TxLineCalculator line, Load load, double length, double f) {
        XYSeries voltage = new XYSeries("|V| (V)"), current = new XYSeries("|I| x |Z0| (V)");
        double z0 = line.getCharacteristicImpedance(f).abs();
        for (int i = 0; i <= POINTS; i++) {
            double z = -length + length * i / POINTS;
            voltage.add(z, line.getVoltage(load, z, f).abs());
            current.add(z, line.getCurrent(load, z, f).abs() * z0);
        }
        XYSeriesCollection data = new XYSeriesCollection();
        data.addSeries(voltage);
        data.addSeries(current);
        JFreeChart chart = chart("Standing wave pattern", "Position z (m), with the load at 0", "Magnitude (V)", data, BLUE, RED);
        chart.getXYPlot().getDomainAxis().setRange(-length, 0);
        chart.getXYPlot().getRangeAxis().setLowerBound(0);
        return chart;
    }

    /** One property from a tenth of the chosen frequency up to twice it. */
    public static JFreeChart againstFrequency(Property property, TxLineCalculator line, Load load, double length, double f0) {
        XYSeriesCollection data = new XYSeriesCollection();
        for (String name : property.series) data.addSeries(new XYSeries(name));
        for (int i = 0; i <= 2 * POINTS; i++) {
            double f = f0 * (0.1 + 1.9 * i / (2 * POINTS));
            double[] values = property.valuesAt(line, load, length, f);
            for (int k = 0; k < values.length; k++) data.getSeries(k).add(f / 1e6, values[k]);
        }
        JFreeChart chart = chart(property.label + " against frequency", "Frequency (MHz)", property.axis, data, BLUE, RED);
        chart.getXYPlot().addDomainMarker(new ValueMarker(f0 / 1e6, Color.GRAY,
            new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] {5f, 4f}, 0f)));
        return chart;
    }

    private static JFreeChart chart(String title, String x, String y, XYSeriesCollection data, Color... colours) {
        JFreeChart chart = ChartFactory.createXYLineChart(title, x, y, data, PlotOrientation.VERTICAL,
            data.getSeriesCount() > 1, true, false);
        chart.setBackgroundPaint(Color.WHITE);
        chart.setPadding(new RectangleInsets(4, 4, 4, 18));
        chart.getTitle().setFont(chart.getTitle().getFont().deriveFont(15f));
        XYPlot plot = chart.getXYPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
        plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer(true, false);
        for (int i = 0; i < colours.length; i++) renderer.setSeriesPaint(i, colours[i]);
        renderer.setBaseStroke(new BasicStroke(2f));
        renderer.setAutoPopulateSeriesStroke(false);
        plot.setRenderer(renderer);
        return chart;
    }
}
