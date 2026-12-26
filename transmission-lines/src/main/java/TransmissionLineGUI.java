import org.jfree.chart.ChartPanel;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

/** Main window of the transmission line calculator. */
public class TransmissionLineGUI extends JFrame {
    private static final int FRAMES_PER_CYCLE = 60;

    private final JComboBox<LineType> lineTypeSelector = new JComboBox<>(LineType.values());
    private final JComboBox<Load.Type> loadTypeSelector = new JComboBox<>(Load.Type.values());
    private final JLabel firstSizeLabel = new JLabel(), secondSizeLabel = new JLabel(), secondLoadLabel = new JLabel();
    private final JTextField firstSizeField = new JTextField(), secondSizeField = new JTextField();
    private final JTextField sigmaCField = new JTextField("5.8e7"), epsilonRField = new JTextField("2.1");
    private final JTextField muRField = new JTextField("1"), sigmaField = new JTextField("0");
    private final JTextField frequencyField = new JTextField("1000");
    private final JTextField loadResistanceField = new JTextField("100"), loadSecondField = new JTextField("50");
    private final JTextField lengthField = new JTextField("0.5");

    private final DiagramPanel lineDiagram = new DiagramPanel(LineType.COAXIAL);
    private final DiagramPanel lumpedDiagram = new DiagramPanel(null);
    private final JTextArea resultsArea = new JTextArea();
    private final ChartPanel wavePanel = new ChartPanel(null);
    private final ChartPanel standingWavePanel = new ChartPanel(null);
    private final ChartPanel frequencyPanel = new ChartPanel(null);
    private final JComboBox<String> waveSelector = new JComboBox<>(new String[] {"Voltage", "Current"});
    private final JComboBox<Charts.Property> propertySelector = new JComboBox<>(Charts.Property.values());
    private final JButton playButton = new JButton("Pause");
    private final JTabbedPane tabs = new JTabbedPane();
    private final Timer animation;

    // The line that is currently shown in the graphs, or null before the first calculation
    private TxLineCalculator line;
    private Load load;
    private double length, frequency;
    private int frame;

    public TransmissionLineGUI() {
        setTitle("Transmission Line Calculator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel left = new JPanel(new BorderLayout(8, 8));
        left.add(createInputPanel(), BorderLayout.NORTH);
        left.setPreferredSize(new Dimension(430, 0));

        JPanel diagrams = new JPanel(new GridLayout(1, 2, 8, 8));
        diagrams.add(lineDiagram);
        diagrams.add(lumpedDiagram);
        JPanel right = new JPanel(new BorderLayout(8, 8));
        right.add(diagrams, BorderLayout.NORTH);
        right.add(createTabs(), BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(new EmptyBorder(12, 12, 12, 12));
        main.add(left, BorderLayout.WEST);
        main.add(right, BorderLayout.CENTER);
        setContentPane(main);

        lineTypeSelector.addActionListener(e -> updateLineType());
        loadTypeSelector.addActionListener(e -> updateLoadType());
        waveSelector.addActionListener(e -> showWaves());
        propertySelector.addActionListener(e -> showFrequencyGraph());
        updateLineType();
        updateLoadType();
        clearResults("Enter the details of the line and the load, then click Calculate.");

        animation = new Timer(40, e -> nextFrame());
        animation.start();
        setSize(1260, 760);
        setLocationRelativeTo(null);
    }

    private JPanel createInputPanel() {
        JPanel linePanel = new JPanel(new GridLayout(0, 2, 8, 6));
        linePanel.setBorder(new TitledBorder("Line"));
        addRow(linePanel, new JLabel("Type of line"), lineTypeSelector);
        addRow(linePanel, firstSizeLabel, firstSizeField);
        addRow(linePanel, secondSizeLabel, secondSizeField);
        addRow(linePanel, new JLabel("Conductor conductivity σc (S/m)"), sigmaCField);
        addRow(linePanel, new JLabel("Insulation permittivity εr"), epsilonRField);
        addRow(linePanel, new JLabel("Insulation permeability μr"), muRField);
        addRow(linePanel, new JLabel("Insulation conductivity σ (S/m)"), sigmaField);
        addRow(linePanel, new JLabel("Frequency (MHz)"), frequencyField);

        JPanel loadPanel = new JPanel(new GridLayout(0, 2, 8, 6));
        loadPanel.setBorder(new TitledBorder("Load"));
        addRow(loadPanel, new JLabel("Type of load"), loadTypeSelector);
        addRow(loadPanel, new JLabel("Resistance R (Ω)"), loadResistanceField);
        addRow(loadPanel, secondLoadLabel, loadSecondField);
        addRow(loadPanel, new JLabel("Line length (m)"), lengthField);

        JButton calculate = new JButton("Calculate");
        calculate.addActionListener(new TransmissionLineListener(this));
        getRootPane().setDefaultButton(calculate);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setBorder(new EmptyBorder(10, 4, 0, 4));
        buttonRow.add(calculate, BorderLayout.CENTER);
        panel.add(linePanel);
        panel.add(loadPanel);
        panel.add(buttonRow);
        return panel;
    }

    private static void addRow(JPanel panel, JLabel label, JComponent input) {
        panel.add(label);
        panel.add(input);
    }

    private JTabbedPane createTabs() {
        resultsArea.setEditable(false);
        resultsArea.setLineWrap(true);
        resultsArea.setWrapStyleWord(true);
        resultsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        resultsArea.setMargin(new Insets(8, 8, 8, 8));

        playButton.addActionListener(e -> {
            if (animation.isRunning()) animation.stop(); else animation.start();
            playButton.setText(animation.isRunning() ? "Pause" : "Play");
        });
        tabs.addTab("Results", new JScrollPane(resultsArea));
        tabs.addTab("Travelling waves", withControls(wavePanel, waveSelector, playButton));
        tabs.addTab("Standing wave", standingWavePanel);
        tabs.addTab("Against frequency", withControls(frequencyPanel, propertySelector));
        return tabs;
    }

    private static JPanel withControls(ChartPanel chart, JComponent... controls) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent control : controls) row.add(control);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(row, BorderLayout.NORTH);
        panel.add(chart, BorderLayout.CENTER);
        return panel;
    }

    private void updateLineType() {
        LineType type = getLineType();
        lineDiagram.setType(type);
        firstSizeLabel.setText(type.firstSize);
        secondSizeLabel.setText(type.secondSize);
        firstSizeField.setText(type.firstExample);
        secondSizeField.setText(type.secondExample);
        muRField.setEnabled(type != LineType.MICROSTRIP);
        if (type == LineType.MICROSTRIP) muRField.setText("1");
        clearResults("Click Calculate to update the results.");
    }

    private void updateLoadType() {
        String secondInput = getLoadType().secondInput;
        loadResistanceField.setEnabled(secondInput != null);
        loadSecondField.setEnabled(secondInput != null);
        secondLoadLabel.setText(secondInput == null ? "Not needed" : secondInput);
        clearResults("Click Calculate to update the results.");
    }

    /** Shows the text results and redraws every graph. */
    public void showResults(String text, TxLineCalculator line, Load load, double length, double frequency) {
        this.line = line;
        this.load = load;
        this.length = length;
        this.frequency = frequency;
        this.frame = 0;
        resultsArea.setText(text);
        resultsArea.setCaretPosition(0);
        showWaves();
        standingWavePanel.setChart(Charts.standingWave(line, load, length, frequency));
        showFrequencyGraph();
    }

    public void showError(String message) {
        clearResults("Error: " + message);
        tabs.setSelectedIndex(0);
    }

    /** Removes old results, so that they are never shown next to the wrong diagram. */
    private void clearResults(String message) {
        line = null;
        resultsArea.setText(message);
        wavePanel.setChart(null);
        standingWavePanel.setChart(null);
        frequencyPanel.setChart(null);
    }

    private boolean isCurrent() { return waveSelector.getSelectedIndex() == 1; }

    private void showWaves() {
        if (line != null) wavePanel.setChart(Charts.waveChart(line, load, length, frequency, isCurrent()));
    }

    private void showFrequencyGraph() {
        if (line == null) return;
        frequencyPanel.setChart(Charts.againstFrequency(
            (Charts.Property) propertySelector.getSelectedItem(), line, load, length, frequency));
    }

    private void nextFrame() {
        if (line == null || !wavePanel.isShowing()) return;
        frame = (frame + 1) % FRAMES_PER_CYCLE;
        wavePanel.getChart().getXYPlot().setDataset(
            Charts.waves(line, load, length, frequency, 2 * Math.PI * frame / FRAMES_PER_CYCLE, isCurrent()));
    }

    // === Inputs, converted to SI units ===
    public LineType getLineType() { return (LineType) lineTypeSelector.getSelectedItem(); }
    private Load.Type getLoadType() { return (Load.Type) loadTypeSelector.getSelectedItem(); }
    public double getFirstSize() { return number(firstSizeField, firstSizeLabel.getText()) / 1000; }
    public double getSecondSize() { return number(secondSizeField, secondSizeLabel.getText()) / 1000; }
    public double getFrequency() { return positive(frequencyField, "Frequency") * 1e6; }
    public double getLineLength() { return positive(lengthField, "Line length"); }

    public Materials getMaterials() {
        return new Materials(number(sigmaCField, "Conductor conductivity"), number(epsilonRField, "Insulation permittivity"),
            number(muRField, "Insulation permeability"), number(sigmaField, "Insulation conductivity"));
    }

    public Load getLoad() {
        Load.Type type = getLoadType();
        if (type.secondInput == null) return new Load(type, 0, 0);
        double second = number(loadSecondField, secondLoadLabel.getText());
        if (type == Load.Type.SERIES_RL) second *= 1e-9;
        if (type == Load.Type.SERIES_RC || type == Load.Type.PARALLEL_RC) second *= 1e-12;
        return new Load(type, number(loadResistanceField, "Resistance"), second);
    }

    private static double number(JTextField field, String name) {
        try {
            double value = Double.parseDouble(field.getText().trim());
            if (Double.isNaN(value) || Double.isInfinite(value)) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a number for \"" + name + "\".");
        }
    }

    private static double positive(JTextField field, String name) {
        double value = number(field, name);
        if (!(value > 0)) throw new IllegalArgumentException(name + " must be greater than 0.");
        return value;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TransmissionLineGUI().setVisible(true));
    }
}
