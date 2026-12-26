import org.jfree.chart.ChartPanel;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.io.IOException;

/** Main window of the network coverage calculator. */
public class MainGUI extends JFrame {
    private RadiationPattern pattern;
    private Geometry geometry;

    private final JTextField nriFileField = new JTextField();
    private final JTextField geoFileField = new JTextField();
    private final JComboBox<RadiationPattern.AngleReference> angleSelector =
        new JComboBox<>(RadiationPattern.AngleReference.values());
    private final JTextField txPowerVField = new JTextField("10");
    private final JTextField txPowerHField = new JTextField("10");
    private final JTextField phaseShiftField = new JTextField("0");
    private final JTextField frequencyField = new JTextField();
    private final JTextField rxXField = new JTextField();
    private final JTextField rxZField = new JTextField();
    private final JComboBox<Integer> maxBouncesSelector = new JComboBox<>(new Integer[] {1, 2, 3});
    private final JTextArea outputArea = new JTextArea();
    private final ChartPanel patternPanel = new ChartPanel(null);
    private final ChartPanel groundPanel = new ChartPanel(null);
    private final ChartPanel timePanel = new ChartPanel(null);
    private final JTabbedPane tabs = new JTabbedPane();

    public MainGUI() {
        setTitle("Network Coverage Calculator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel left = new JPanel(new BorderLayout(10, 10));
        left.add(createFilePanel(), BorderLayout.NORTH);
        JPanel inputs = new JPanel(new BorderLayout(10, 10));
        inputs.add(createInputPanel(), BorderLayout.NORTH);
        left.add(inputs, BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(400, 0));

        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        outputArea.setMargin(new Insets(8, 8, 8, 8));
        outputArea.setText("Choose an antenna file and a geometry file, then enter the receiver position.");
        tabs.addTab("Results", new JScrollPane(outputArea));
        tabs.addTab("Ground and paths", groundPanel);
        tabs.addTab("Time domain", timePanel);
        tabs.addTab("Antenna pattern", patternPanel);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(new EmptyBorder(12, 12, 12, 12));
        main.add(left, BorderLayout.WEST);
        main.add(tabs, BorderLayout.CENTER);
        setContentPane(main);
        setSize(1240, 720);
        setLocationRelativeTo(null);
    }

    private JPanel createFilePanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.setBorder(new TitledBorder("Files"));
        panel.add(createFileRow("Antenna pattern (.nri):", nriFileField, "nri", this::loadPattern));
        panel.add(createFileRow("Geometry (.geo):", geoFileField, "geo", this::loadGeometry));
        JPanel angleRow = new JPanel(new GridLayout(1, 2, 8, 8));
        angleRow.add(new JLabel("Pattern angle starts at:"));
        angleRow.add(angleSelector);
        angleSelector.addActionListener(e -> updatePattern());
        panel.add(angleRow);
        return panel;
    }

    private interface FileLoader { void load(File file); }

    private JPanel createFileRow(String text, JTextField field, String extension, FileLoader loader) {
        field.setEditable(false);
        JButton browse = new JButton("Browse");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(lastFolder());
            chooser.setFileFilter(new FileNameExtensionFilter("." + extension + " files", extension));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) loader.load(chooser.getSelectedFile());
        });
        JPanel row = new JPanel(new BorderLayout(6, 2));
        row.add(new JLabel(text), BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        row.add(browse, BorderLayout.EAST);
        return row;
    }

    private File lastFolder() {
        for (JTextField field : new JTextField[] {geoFileField, nriFileField}) {
            if (!field.getText().isEmpty()) return new File(field.getText()).getParentFile();
        }
        File examples = new File("examples");
        return examples.isDirectory() ? examples : new File(".");
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.setBorder(new TitledBorder("Inputs"));
        addRow(panel, "V pol power (W):", txPowerVField);
        addRow(panel, "H pol power (W):", txPowerHField);
        addRow(panel, "H pol phase shift (degrees):", phaseShiftField);
        addRow(panel, "Frequency (MHz):", frequencyField);
        addRow(panel, "Receiver x (m):", rxXField);
        addRow(panel, "Receiver z (m):", rxZField);
        addRow(panel, "Maximum reflections per path:", maxBouncesSelector);
        JButton calculate = new JButton("Calculate fields");
        calculate.addActionListener(e -> calculateFields());
        panel.add(new JLabel());
        panel.add(calculate);
        return panel;
    }

    private static void addRow(JPanel panel, String text, JComponent input) {
        panel.add(new JLabel(text));
        panel.add(input);
    }

    void loadPattern(File file) {
        try {
            pattern = FileReaderUtils.readRadiationPattern(file.getPath());
            nriFileField.setText(file.getPath());
            frequencyField.setText(String.valueOf(pattern.getFrequency() / 1e6));
            updatePattern();
            outputArea.setText("Loaded " + file.getName() + "\n  Frequency: " + pattern.getFrequency() / 1e6
                + " MHz\n  Directivity: " + pattern.getDirectivity());
        } catch (IOException e) {
            showError(e);
        }
    }

    void loadGeometry(File file) {
        try {
            geometry = FileReaderUtils.readGeometry(file.getPath());
            geoFileField.setText(file.getPath());
            groundPanel.setChart(PlotUtils.groundAndPaths(geometry, null));
            outputArea.setText("Loaded " + file.getName()
                + "\n  Antenna: x = " + geometry.getAntennaX() + " m, z = " + geometry.getAntennaZ() + " m"
                + "\n  Soil: σ = " + geometry.getSoilSigma() + " S/m, εr = " + geometry.getSoilEpsilonR()
                + ", μr = " + geometry.getSoilMuR());
        } catch (IOException e) {
            showError(e);
        }
    }

    private void updatePattern() {
        if (pattern == null) return;
        pattern.setAngleReference((RadiationPattern.AngleReference) angleSelector.getSelectedItem());
        patternPanel.setChart(PlotUtils.antennaPattern(pattern));
    }

    private void calculateFields() {
        try {
            if (pattern == null || geometry == null) {
                throw new IllegalArgumentException("Choose an antenna file and a geometry file first.");
            }
            SimulationParameters parameters = new SimulationParameters(
                number(txPowerVField, "the V pol power"), number(txPowerHField, "the H pol power"),
                number(phaseShiftField, "the phase shift"), number(frequencyField, "the frequency") * 1e6,
                number(rxXField, "receiver x"), number(rxZField, "receiver z"),
                (Integer) maxBouncesSelector.getSelectedItem());
            FieldResults results = EMFieldCalculator.calculate(parameters, pattern, geometry);
            outputArea.setText(results.toReport());
            outputArea.setCaretPosition(0);
            groundPanel.setChart(PlotUtils.groundAndPaths(geometry, results));
            timePanel.setChart(PlotUtils.timeDomain(results));
        } catch (IllegalArgumentException e) {
            showError(e);
        }
    }

    private void showError(Exception e) {
        outputArea.setText("Error: " + e.getMessage());
        tabs.setSelectedIndex(0);
    }

    private static double number(JTextField field, String name) {
        try {
            double value = Double.parseDouble(field.getText().trim());
            if (Double.isNaN(value) || Double.isInfinite(value)) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a number for " + name + ".");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainGUI().setVisible(true));
    }
}
