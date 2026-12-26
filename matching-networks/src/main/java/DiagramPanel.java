import javax.swing.JPanel;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/** Draws the circuit diagram of the selected matching network, with its values once they are known. */
public class DiagramPanel extends JPanel {
    public static final String QUARTER_WAVE = "Quarter Wave Transformer";
    public static final String SERIES_FIRST = "Lumped Series First";
    public static final String SHUNT_FIRST = "Lumped Shunt First";
    public static final String SINGLE_STUB = "Single Stub Matching";

    private static final Color LINE = new Color(40, 40, 40);
    private static final Color PART = new Color(0, 90, 170);
    private static final int TOP = 70, BOTTOM = 170; // Height of the two conductors

    private String network = QUARTER_WAVE;
    private String[] labels = {};

    public DiagramPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(520, 230));
    }

    /** Labels are the values to show, or empty to show only the symbols. */
    public void show(String network, String... labels) {
        this.network = network;
        this.labels = labels;
        repaint();
    }

    private String label(int index, String fallback) {
        return index < labels.length ? labels[index] : fallback;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double scale = Math.min(getWidth() / 520.0, getHeight() / 230.0);
        g.translate((getWidth() - 520 * scale) / 2, (getHeight() - 230 * scale) / 2);
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(2f));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));

        g.setFont(g.getFont().deriveFont(Font.BOLD, 14f));
        text(g, network, 260, 24, LINE);
        g.setFont(g.getFont().deriveFont(Font.PLAIN, 13f));

        if (network.contains("Quarter Wave")) drawQuarterWave(g);
        else if (network.contains("Series First")) drawLumped(g, true);
        else if (network.contains("Shunt First")) drawLumped(g, false);
        else drawSingleStub(g);
        g.dispose();
    }

    private void drawQuarterWave(Graphics2D g) {
        transmissionLine(g, 40, 150, "Z0");
        transmissionLine(g, 170, 350, label(0, "Z1 = √(Z0 RL)"));
        wire(g, 150, TOP, 170, TOP);
        wire(g, 150, BOTTOM, 170, BOTTOM);
        dimension(g, 170, 350, 200, label(1, "λ/4"));
        load(g, 350, 440, "RL");
        inputArrow(g, 160);
    }

    private void drawLumped(Graphics2D g, boolean seriesFirst) {
        transmissionLine(g, 40, 130, "Z0");
        int seriesX = seriesFirst ? 330 : 220;
        int shuntX = seriesFirst ? 210 : 320;
        wire(g, 130, TOP, 440, TOP);
        wire(g, 130, BOTTOM, 440, BOTTOM);
        box(g, seriesX, TOP, 60, 26, "jX");
        text(g, label(0, ""), seriesX, TOP - 20, PART);
        wire(g, shuntX, TOP, shuntX, BOTTOM);
        box(g, shuntX, 120, 30, 46, "jB");
        dot(g, shuntX, TOP);
        dot(g, shuntX, BOTTOM);
        text(g, label(1, ""), shuntX, BOTTOM + 22, PART);
        load(g, 400, 440, "ZL");
        inputArrow(g, 150);
    }

    private void drawSingleStub(Graphics2D g) {
        boolean shorted = labels.length > 2 && labels[2].equals("short");
        transmissionLine(g, 40, 140, "Z0");
        transmissionLine(g, 250, 390, "Z0");
        wire(g, 140, TOP, 250, TOP);
        wire(g, 140, BOTTOM, 250, BOTTOM);
        // Stub: a second pair of conductors that hangs down from the junction
        g.setColor(PART);
        g.setStroke(new BasicStroke(5f));
        g.drawLine(185, TOP + 20, 185, 150);
        g.drawLine(215, TOP + 20, 215, 150);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(185, TOP + 20, 185, TOP);
        g.drawLine(215, TOP + 20, 230, TOP + 20);
        g.drawLine(230, TOP + 20, 230, BOTTOM);
        if (shorted) g.drawLine(185, 150, 215, 150);
        dot(g, 185, TOP);
        dot(g, 230, BOTTOM);
        text(g, "Z0", 200, 115, PART);
        text(g, label(1, "l"), 185, 207, PART);
        text(g, labels.length > 2 ? labels[2] + " circuit" : "open or short", 185, 223, PART);
        dimension(g, 235, 390, 200, label(0, "d"));
        load(g, 390, 450, "ZL");
        inputArrow(g, 132);
    }

    private void transmissionLine(Graphics2D g, int x1, int x2, String name) {
        g.setColor(LINE);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.drawLine(x1, TOP, x2, TOP);
        g.drawLine(x1, BOTTOM, x2, BOTTOM);
        g.setStroke(new BasicStroke(2f));
        text(g, name, (x1 + x2) / 2, 125, LINE);
    }

    private void load(Graphics2D g, int wireStart, int x, String name) {
        wire(g, wireStart, TOP, x, TOP);
        wire(g, wireStart, BOTTOM, x, BOTTOM);
        wire(g, x, TOP, x, BOTTOM);
        box(g, x, 120, 34, 50, name);
    }

    private void inputArrow(Graphics2D g, int x) {
        g.setColor(PART);
        g.drawLine(x - 8, 190, x - 8, 178);
        g.drawLine(x - 8, 178, x + 8, 178);
        g.drawLine(x + 8, 178, x + 3, 174);
        g.drawLine(x + 8, 178, x + 3, 182);
        text(g, "Zin", x - 24, 194, PART);
    }

    private void dimension(Graphics2D g, int x1, int x2, int y, String name) {
        g.setColor(PART);
        g.drawLine(x1, y, x2, y);
        for (int x : new int[] {x1, x2}) g.drawLine(x, y - 5, x, y + 5);
        text(g, name, (x1 + x2) / 2, y + 18, PART);
    }

    private void wire(Graphics2D g, int x1, int y1, int x2, int y2) {
        g.setColor(LINE);
        g.drawLine(x1, y1, x2, y2);
    }

    private void dot(Graphics2D g, int x, int y) {
        g.fill(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
    }

    private void box(Graphics2D g, int x, int y, int width, int height, String name) {
        g.setColor(Color.WHITE);
        g.fillRect(x - width / 2, y - height / 2, width, height);
        g.setColor(PART);
        g.drawRect(x - width / 2, y - height / 2, width, height);
        text(g, name, x, y + 5, PART);
    }

    private void text(Graphics2D g, String value, int centreX, int y, Color colour) {
        g.setColor(colour);
        g.drawString(value, centreX - g.getFontMetrics().stringWidth(value) / 2, y);
    }
}
