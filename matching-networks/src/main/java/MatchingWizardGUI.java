import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class MatchingWizardGUI extends JFrame {
    private JTextField Z0Input, RLInput, XLInput, f0Input, epsilonInput, heightInput;
    private JTextArea resultsArea;
    private JLabel diagramLabel;
    private JComboBox<String> networkSelector;

    public MatchingWizardGUI() {
        setTitle("Impedance Matching Wizard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // === Top Panel with Diagram and Dropdown ===
        JPanel topPanel = new JPanel(new BorderLayout());
        diagramLabel = new JLabel();
        diagramLabel.setHorizontalAlignment(SwingConstants.CENTER);
        diagramLabel.setIcon(new ImageIcon("QuarterWaveTransformer.png")); // default image

        // Dropdown Menu
        String[] networkTypes = {
            "Quarter Wave Transformer",
            "Lumped Series First",
            "Lumped Shunt First",
            "Single Stub Matching"
        };
        networkSelector = new JComboBox<>(networkTypes);
        networkSelector.addActionListener(e -> updateDiagram());

        topPanel.add(networkSelector, BorderLayout.NORTH);
        topPanel.add(diagramLabel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.PAGE_START);

        // === Input Panel ===
        JPanel inputPanel = new JPanel(new GridLayout(6, 2, 5, 5));
        Z0Input = new JTextField();
        RLInput = new JTextField();
        XLInput = new JTextField();
        f0Input = new JTextField();
        epsilonInput = new JTextField();
        heightInput = new JTextField();

        inputPanel.add(new JLabel("Characteristic Impedance (Z0, Ω):"));
        inputPanel.add(Z0Input);
        inputPanel.add(new JLabel("Load Resistance (RL, Ω):"));
        inputPanel.add(RLInput);
        inputPanel.add(new JLabel("Load Reactance (XL, Ω):"));
        inputPanel.add(XLInput);
        inputPanel.add(new JLabel("Center Frequency (f0, Hz):"));
        inputPanel.add(f0Input);
        inputPanel.add(new JLabel("Substrate Permittivity (ε):"));
        inputPanel.add(epsilonInput);
        inputPanel.add(new JLabel("Substrate Height (m):"));
        inputPanel.add(heightInput);

        add(inputPanel, BorderLayout.CENTER);

        // === Button ===
        JButton runButton = new JButton("Run Wizard");
        runButton.setFont(new Font("SansSerif", Font.PLAIN, 12)); // Reduced size
        runButton.addActionListener(new MatchingWizardListener(this));
        add(runButton, BorderLayout.EAST);

        // === Results Area ===
        resultsArea = new JTextArea(20, 60);
        resultsArea.setEditable(false);
        add(new JScrollPane(resultsArea), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
    }

    private void updateDiagram() {
        String selected = (String) networkSelector.getSelectedItem();
        String filename = "QuarterWaveTransformer.png"; // fallback

        switch (selected) {
            case "Lumped Series First":
                filename = "LumpedSeriesFirst.png";
                break;
            case "Lumped Shunt First":
                filename = "LumpedShuntFirst.png";
                break;
            case "Single Stub Matching":
                filename = "SingleStubMatching.png";
                break;
            case "Quarter Wave Transformer":
                filename = "QuarterWaveTransformer.png";
                break;
        }

        diagramLabel.setIcon(new ImageIcon("images/" + filename));
    }

    // === Getters ===
    public String getZ0Input() { return Z0Input.getText(); }
    public String getRLInput() { return RLInput.getText(); }
    public String getXLInput() { return XLInput.getText(); }
    public String getF0Input() { return f0Input.getText(); }
    public String getEpsilonInput() { return epsilonInput.getText(); }
    public String getHeightInput() { return heightInput.getText(); }

    public void displayResults(String results) {
        resultsArea.setText(results);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MatchingWizardGUI().setVisible(true));
    }
}
