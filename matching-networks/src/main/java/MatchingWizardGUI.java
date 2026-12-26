import org.apache.commons.math3.complex.Complex;
import org.jfree.chart.ChartPanel;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Locale;

/** Main window. Solves one chosen network, or lets the wizard compare them all. */
public class MatchingWizardGUI extends JFrame {
    private static final String[] NETWORKS = {
        DiagramPanel.QUARTER_WAVE, DiagramPanel.SERIES_FIRST, DiagramPanel.SHUNT_FIRST, DiagramPanel.SINGLE_STUB
    };

    private final JComboBox<String> networkSelector = new JComboBox<>(NETWORKS);
    private final JComboBox<MatchingWizard.Goal> goalSelector = new JComboBox<>(MatchingWizard.Goal.values());
    private final JComboBox<MatchingSolution> solutionSelector = new JComboBox<>();
    private final JTextField z0Input = new JTextField("50");
    private final JTextField rlInput = new JTextField("100");
    private final JTextField xlInput = new JTextField("0");
    private final JTextField f0Input = new JTextField("1000");
    private final JTextField epsilonInput = new JTextField();
    private final JTextField heightInput = new JTextField();
    private final JTextArea resultsArea = new JTextArea();
    private final DiagramPanel diagram = new DiagramPanel();
    private final ChartPanel impedancePanel = new ChartPanel(null);
    private final ChartPanel swrPanel = new ChartPanel(null);
    private final DefaultTableModel rankingModel = new DefaultTableModel(
        new String[] {"Rank", "Solution", "Score", "Bandwidth", "Line length"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTabbedPane tabs = new JTabbedPane();

    public MatchingWizardGUI() {
        setTitle("Impedance Matching Wizard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel left = new JPanel(new BorderLayout(10, 10));
        left.add(diagram, BorderLayout.NORTH);
        left.add(createInputPanel(), BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(new EmptyBorder(12, 12, 12, 12));
        main.add(left, BorderLayout.WEST);
        main.add(createResultsPanel(), BorderLayout.CENTER);
        setContentPane(main);

        networkSelector.addActionListener(e -> updateDiagram());
        solutionSelector.addActionListener(e -> showSolution((MatchingSolution) solutionSelector.getSelectedItem()));

        setSize(1180, 720);
        setLocationRelativeTo(null);
        updateDiagram();
    }

    private JPanel createInputPanel() {
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        addRow(fields, "Matching network:", networkSelector);
        addRow(fields, "Line impedance Z0 (Ω):", z0Input);
        addRow(fields, "Load resistance RL (Ω):", rlInput);
        addRow(fields, "Load reactance XL (Ω):", xlInput);
        addRow(fields, "Frequency f0 (MHz):", f0Input);
        addRow(fields, "Substrate permittivity εr (optional):", epsilonInput);
        addRow(fields, "Substrate height (mm, optional):", heightInput);
        addRow(fields, "Wizard goal:", goalSelector);

        JButton solveButton = new JButton("Solve selected network");
        solveButton.addActionListener(e -> solveSelected());
        JButton wizardButton = new JButton("Run wizard");
        wizardButton.addActionListener(new MatchingWizardListener(this));
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 8));
        buttons.add(solveButton);
        buttons.add(wizardButton);

        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.add(fields, BorderLayout.NORTH);
        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.add(buttons, BorderLayout.NORTH);
        panel.add(buttonRow, BorderLayout.CENTER);
        return panel;
    }

    private static void addRow(JPanel panel, String text, JComponent input) {
        panel.add(new JLabel(text));
        panel.add(input);
    }

    private JPanel createResultsPanel() {
        resultsArea.setEditable(false);
        resultsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        resultsArea.setLineWrap(true);
        resultsArea.setWrapStyleWord(true);
        resultsArea.setMargin(new Insets(8, 8, 8, 8));
        resultsArea.setText("Enter the load, then solve one network or run the wizard.");
        JTable ranking = new JTable(rankingModel);
        ranking.setRowHeight(24);
        ranking.getColumnModel().getColumn(1).setPreferredWidth(320);

        tabs.addTab("Results", new JScrollPane(resultsArea));
        tabs.addTab("Input impedance", impedancePanel);
        tabs.addTab("SWR", swrPanel);
        tabs.addTab("Wizard ranking", new JScrollPane(ranking));

        JPanel selectorRow = new JPanel(new BorderLayout(8, 8));
        selectorRow.add(new JLabel("Solution shown in the diagram and graphs:"), BorderLayout.WEST);
        selectorRow.add(solutionSelector, BorderLayout.CENTER);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(selectorRow, BorderLayout.NORTH);
        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }

    private void updateDiagram() {
        diagram.show((String) networkSelector.getSelectedItem());
    }

    private void solveSelected() {
        try {
            MatchingNetwork network = createSelectedNetwork();
            rankingModel.setRowCount(0);
            showResults(network.getOutput(), network.getSolutions());
            if (network.getSolutions().isEmpty()) updateDiagram();
        } catch (IllegalArgumentException e) {
            showError(e);
        }
    }

    private MatchingNetwork createSelectedNetwork() {
        double z0 = getZ0(), f0 = getF0();
        Complex zl = getZL();
        Double er = getEpsilon(), height = getSubstrateHeight();
        boolean microstrip = er != null && height != null;
        switch ((String) networkSelector.getSelectedItem()) {
            case DiagramPanel.SERIES_FIRST:
                return new LumpedSeriesFirst(z0, zl, f0);
            case DiagramPanel.SHUNT_FIRST:
                return new LumpedShuntFirst(z0, zl, f0);
            case DiagramPanel.SINGLE_STUB:
                return microstrip ? new SingleStubMicrostrip(z0, zl, f0, er, height) : new SingleStub(z0, zl, f0);
            default:
                return microstrip ? new QuarterWaveTransformerMicrostrip(z0, zl, f0, er, height)
                    : new QuarterWaveTransformer(z0, zl, f0);
        }
    }

    /** Shows the text, and makes every solution available in the diagram and graphs. */
    public void showResults(String text, List<MatchingSolution> solutions) {
        resultsArea.setText(text);
        resultsArea.setCaretPosition(0);
        solutionSelector.removeAllItems();
        impedancePanel.setChart(null);
        swrPanel.setChart(null);
        for (MatchingSolution s : solutions) solutionSelector.addItem(s);
        tabs.setSelectedIndex(0);
    }

    public void showRanking(MatchingWizard wizard) {
        rankingModel.setRowCount(0);
        int rank = 1;
        for (MatchingSolution s : wizard.getRanked()) {
            rankingModel.addRow(new Object[] {rank++, s.getName(),
                String.format(Locale.US, "%.0f", wizard.score(s)), RF.si(s.getBandwidth(), "Hz"),
                s.getLength() == 0 ? "none" : RF.si(s.getLength(), "m")});
        }
    }

    private void showSolution(MatchingSolution s) {
        if (s == null) return;
        diagram.show(s.getName().split(",")[0], s.getLabels());
        impedancePanel.setChart(ChartFactoryUtils.impedanceChart(s));
        swrPanel.setChart(ChartFactoryUtils.swrChart(s));
    }

    public void showError(IllegalArgumentException e) {
        rankingModel.setRowCount(0);
        showResults("Error: " + e.getMessage(), List.of());
        updateDiagram();
    }

    // === Inputs, converted to SI units ===
    public double getZ0() { return number(z0Input, "Z0"); }
    public Complex getZL() { return new Complex(number(rlInput, "RL"), number(xlInput, "XL")); }
    public double getF0() { return number(f0Input, "the frequency") * 1e6; }
    public Double getEpsilon() { return optionalNumber(epsilonInput, "the permittivity", heightInput); }
    public MatchingWizard.Goal getGoal() { return (MatchingWizard.Goal) goalSelector.getSelectedItem(); }

    public Double getSubstrateHeight() {
        Double millimetres = optionalNumber(heightInput, "the substrate height", epsilonInput);
        return millimetres == null ? null : millimetres / 1000;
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

    /** Both substrate fields can be blank, but filling in only one is a mistake. */
    private static Double optionalNumber(JTextField field, String name, JTextField partner) {
        if (field.getText().isBlank() && partner.getText().isBlank()) return null;
        return number(field, name);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MatchingWizardGUI().setVisible(true));
    }
}
