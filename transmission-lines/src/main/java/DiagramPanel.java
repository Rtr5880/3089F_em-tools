import javax.swing.JPanel;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Draws the shape of the selected line, or the lumped element circuit that models a short piece of it. */
public class DiagramPanel extends JPanel {
    private static final int WIDTH = 380, HEIGHT = 200;
    private static final Color LINE = new Color(40, 40, 40), LABEL = new Color(0, 90, 170);
    private static final Color METAL = new Color(205, 130, 70), INSULATION = new Color(222, 236, 246);

    private LineType type; // Null draws the lumped element model

    public DiagramPanel(LineType type) {
        this.type = type;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
    }

    public void setType(LineType type) {
        this.type = type;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double scale = Math.min(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        g.translate((getWidth() - WIDTH * scale) / 2, (getHeight() - HEIGHT * scale) / 2);
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(1.8f));

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        text(g, type == null ? "Lumped element model of a short length Δz" : type + " line", WIDTH / 2, 18, LINE);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        if (type == null) drawLumpedModel(g);
        else switch (type) {
            case COAXIAL: drawCoaxial(g); break;
            case TWO_WIRE: drawTwoWire(g); break;
            case PARALLEL_PLATE: drawParallelPlate(g); break;
            default: drawMicrostrip(g);
        }
        g.dispose();
    }

    private void drawCoaxial(Graphics2D g) {
        int x = 150, y = 112;
        circle(g, x, y, 78, METAL);
        circle(g, x, y, 66, INSULATION);
        circle(g, x, y, 22, METAL);
        arrow(g, x, y, x + 19, y - 11);
        arrow(g, x, y, x - 47, y + 47);
        text(g, "a", x + 4, y - 9, LABEL);
        text(g, "b", x - 38, y + 26, LABEL);
        key(g, 256, 90);
    }

    private void drawTwoWire(Graphics2D g) {
        g.setColor(INSULATION);
        g.fillRoundRect(30, 45, 320, 120, 30, 30);
        circle(g, 110, 95, 24, METAL);
        circle(g, 270, 95, 24, METAL);
        dimension(g, 110, 140, 270, 140, "D", 190, 157);
        g.setColor(LINE);
        g.drawLine(110, 95, 110, 145);
        g.drawLine(270, 95, 270, 145);
        dimension(g, 86, 60, 134, 60, "d", 146, 64);
        text(g, "insulation (εr, μr, σ)", 190, 186, LINE);
    }

    private void drawParallelPlate(Graphics2D g) {
        plate(g, 60, 128, 220, 12, 60, METAL);
        plate(g, 60, 76, 220, 52, 60, INSULATION);
        plate(g, 60, 64, 220, 12, 60, METAL);
        dimension(g, 60, 158, 280, 158, "w", 170, 174);
        dimension(g, 45, 76, 45, 128, "h", 32, 106);
        text(g, "insulation (εr, μr, σ)", 170, 107, LINE);
    }

    private void drawMicrostrip(Graphics2D g) {
        plate(g, 50, 142, 240, 9, 55, METAL);
        plate(g, 50, 90, 240, 52, 55, INSULATION);
        plate(g, 130, 82, 80, 8, 55, METAL);
        dimension(g, 130, 104, 210, 104, "w", 170, 119);
        dimension(g, 36, 90, 36, 142, "h", 24, 120);
        text(g, "substrate (εr, σ)", 240, 133, LINE);
        text(g, "ground plane", 170, 170, LINE);
    }

    private void drawLumpedModel(Graphics2D g) {
        int top = 72, bottom = 160;
        g.setColor(LINE);
        g.drawLine(25, top, 50, top);
        resistor(g, 50, top, 100, top);
        g.drawLine(100, top, 125, top);
        inductor(g, 125, 180, top);
        g.drawLine(180, top, 350, top);
        g.drawLine(25, bottom, 350, bottom);
        g.drawLine(225, top, 225, 95);
        resistor(g, 225, 95, 225, 137);
        g.drawLine(225, 137, 225, bottom);
        g.drawLine(290, top, 290, 111);
        g.drawLine(276, 111, 304, 111);
        g.drawLine(276, 121, 304, 121);
        g.drawLine(290, 121, 290, bottom);
        for (int x : new int[] {225, 290}) for (int y : new int[] {top, bottom}) dot(g, x, y, true);
        for (int x : new int[] {25, 350}) for (int y : new int[] {top, bottom}) dot(g, x, y, false);
        text(g, "R'Δz", 75, 56, LABEL);
        text(g, "L'Δz", 152, 56, LABEL);
        text(g, "G'Δz", 196, 121, LABEL);
        text(g, "C'Δz", 324, 121, LABEL);
        dimension(g, 25, 180, 350, 180, "Δz", 187, 196);
    }

    // === Drawing helpers ===

    private void key(Graphics2D g, int x, int y) {
        g.setColor(METAL);
        g.fillRect(x, y, 14, 14);
        g.setColor(INSULATION);
        g.fillRect(x, y + 26, 14, 14);
        g.setColor(LINE);
        g.drawRect(x, y, 14, 14);
        g.drawRect(x, y + 26, 14, 14);
        g.drawString("conductor", x + 21, y + 12);
        g.drawString("insulation", x + 21, y + 38);
        g.drawString("(εr, μr, σ)", x + 21, y + 54);
    }

    /** A flat slab with its front face at (x, y), drawn at an angle to show depth. */
    private void plate(Graphics2D g, int x, int y, int width, int height, int depth, Color colour) {
        int rise = 22;
        Path2D top = polygon(x, y, x + width, y, x + width + depth, y - rise, x + depth, y - rise);
        Path2D side = polygon(x + width, y, x + width + depth, y - rise, x + width + depth, y - rise + height, x + width, y + height);
        Rectangle front = new Rectangle(x, y, width, height);
        Shape[] faces = {top, side, front};
        Color[] shades = {colour.brighter(), colour.darker(), colour};
        for (int i = 0; i < 3; i++) {
            g.setColor(shades[i]);
            g.fill(faces[i]);
            g.setColor(LINE);
            g.draw(faces[i]);
        }
    }

    private static Path2D polygon(double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
        path.closePath();
        return path;
    }

    private void circle(Graphics2D g, int x, int y, int radius, Color fill) {
        Shape circle = new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius);
        g.setColor(fill);
        g.fill(circle);
        g.setColor(LINE);
        g.draw(circle);
    }

    private void dot(Graphics2D g, int x, int y, boolean filled) {
        Shape dot = new Ellipse2D.Double(x - 3, y - 3, 6, 6);
        g.setColor(filled ? LINE : Color.WHITE);
        g.fill(dot);
        g.setColor(LINE);
        g.draw(dot);
    }

    private void resistor(Graphics2D g, int x1, int y1, int x2, int y2) {
        Path2D path = new Path2D.Double();
        path.moveTo(x1, y1);
        double dx = (x2 - x1) / 12.0, dy = (y2 - y1) / 12.0;
        boolean horizontal = y1 == y2;
        for (int i = 0; i < 6; i++) {
            double offset = i % 2 == 0 ? -8 : 8, step = 2 * i + 1;
            path.lineTo(x1 + dx * step + (horizontal ? 0 : offset), y1 + dy * step + (horizontal ? offset : 0));
        }
        path.lineTo(x2, y2);
        g.draw(path);
    }

    private void inductor(Graphics2D g, int x1, int x2, int y) {
        double size = (x2 - x1) / 4.0;
        for (int i = 0; i < 4; i++) g.draw(new Arc2D.Double(x1 + i * size, y - size / 2, size, size, 0, 180, Arc2D.OPEN));
    }

    private void dimension(Graphics2D g, int x1, int y1, int x2, int y2, String name, int textX, int textY) {
        arrow(g, x1, y1, x2, y2);
        arrow(g, x2, y2, x1, y1);
        text(g, name, textX, textY, LABEL);
    }

    private void arrow(Graphics2D g, int x1, int y1, int x2, int y2) {
        g.setColor(LABEL);
        g.drawLine(x1, y1, x2, y2);
        double angle = Math.atan2(y2 - y1, x2 - x1);
        for (double turn : new double[] {2.6, -2.6}) {
            g.drawLine(x2, y2, (int) Math.round(x2 + 7 * Math.cos(angle + turn)), (int) Math.round(y2 + 7 * Math.sin(angle + turn)));
        }
    }

    private void text(Graphics2D g, String value, int centreX, int y, Color colour) {
        g.setColor(colour);
        g.drawString(value, centreX - g.getFontMetrics().stringWidth(value) / 2, y);
    }
}
