import javax.swing.*;
import java.awt.*;

public class TransmissionLineGUI extends JFrame {
    private JComboBox<String> lineTypeDropdown;
    private JTextField sigmaCField, freqField, epsilonRField, sigmaField, dim1Field, dim2Field;
    private JTextField zlRealField, zlImagField, dField;
    private JButton calculateBasicButton, calculateLoadButton;
    private JTextArea basicResultsArea, loadResultsArea;
    private JLabel diagramLabel, lumpedDiagramLabel;

    public TransmissionLineGUI() {
        setTitle("Transmission Line Calculator");
        setSize(750, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        // ********** Top Panel: Dropdown and Diagrams **********
        JPanel topPanel = new JPanel(new BorderLayout());

        // Dropdown menu
        JPanel dropdownPanel = new JPanel();
        dropdownPanel.setLayout(new BoxLayout(dropdownPanel, BoxLayout.Y_AXIS));

        JLabel dropdownNote = new JLabel("<html><b>Note:</b> Select line type below ⬇</html>", SwingConstants.CENTER);
        dropdownNote.setForeground(Color.BLUE);
        dropdownPanel.add(dropdownNote);

        lineTypeDropdown = new JComboBox<>(new String[]{"Coaxial", "TwoWire", "ParallelPlate"});
        dropdownPanel.add(lineTypeDropdown);
        topPanel.add(dropdownPanel, BorderLayout.NORTH);

        // Diagram panel
        JPanel diagramPanel = new JPanel(new GridLayout(1, 2, 5, 5));

        // Lumped Model (Static Image)
        lumpedDiagramLabel = new JLabel(new ImageIcon("images/lumped_model.png"));
        diagramPanel.add(lumpedDiagramLabel);

        // Transmission Line Diagram (Updates with selection)
        diagramLabel = new JLabel(new ImageIcon("images/coaxial.png")); // Default to Coaxial
        diagramPanel.add(diagramLabel);

        topPanel.add(diagramPanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // ********** Main Content Panel **********
        JPanel mainPanel = new JPanel(new GridLayout(2, 1, 5, 5));

        // ********** Panel 2: Basic Parameters **********
        JPanel basicInputPanel = new JPanel(new BorderLayout(5, 5));
        basicInputPanel.setBorder(BorderFactory.createTitledBorder("Enter Transmission Line Parameters"));

        // Default values warning
        JLabel defaultsWarning = new JLabel("<html><i style='color:red'>Note: Constants default to (ε_r=1, σ=0) if left empty.</i></html>");
        JPanel basicFieldsPanel = new JPanel(new GridLayout(6, 2, 5, 5));

        // Input Fields
        addFieldPair(basicFieldsPanel, "σ_c (S/m):", sigmaCField = new JTextField());
        addFieldPair(basicFieldsPanel, "Frequency (Hz):", freqField = new JTextField());
        addFieldPair(basicFieldsPanel, "ε_r (Relative Permittivity):", epsilonRField = new JTextField());
        addFieldPair(basicFieldsPanel, "σ (S/m):", sigmaField = new JTextField());
        addFieldPair(basicFieldsPanel, "Dimension 1 (Inner radius/Width/Diameter) (m):", dim1Field = new JTextField());
        addFieldPair(basicFieldsPanel, "Dimension 2 (Outer radius/Thickness/Distance) (m):", dim2Field = new JTextField());

        basicInputPanel.add(basicFieldsPanel, BorderLayout.NORTH);

        // Calculate button panel
        JPanel basicButtonPanel = new JPanel(new FlowLayout());
        calculateBasicButton = createStyledButton("Calculate Basic Parameters");
        basicButtonPanel.add(calculateBasicButton);
        basicInputPanel.add(basicButtonPanel, BorderLayout.CENTER);

        // Results area with warning
        JPanel basicSouthPanel = new JPanel(new BorderLayout());
        basicSouthPanel.add(defaultsWarning, BorderLayout.NORTH);
        basicResultsArea = new JTextArea(5, 30);
        JScrollPane basicScrollPane = new JScrollPane(basicResultsArea);
        basicSouthPanel.add(basicScrollPane, BorderLayout.CENTER);
        basicInputPanel.add(basicSouthPanel, BorderLayout.SOUTH);

        mainPanel.add(basicInputPanel);

        // ********** Panel 3: Load-Dependent Parameters **********
        JPanel loadInputPanel = new JPanel(new BorderLayout(5, 5));
        loadInputPanel.setBorder(BorderFactory.createTitledBorder("Enter Load Parameters"));
        JPanel loadFieldsPanel = new JPanel(new GridLayout(3, 2, 5, 5));

        addFieldPair(loadFieldsPanel, "Z_L (Real) Ω:", zlRealField = new JTextField());
        addFieldPair(loadFieldsPanel, "Z_L (Imaginary) Ω:", zlImagField = new JTextField());
        addFieldPair(loadFieldsPanel, "Distance (d) (m):", dField = new JTextField());

        loadInputPanel.add(loadFieldsPanel, BorderLayout.NORTH);

        // Calculate button panel
        JPanel loadButtonPanel = new JPanel(new FlowLayout());
        calculateLoadButton = createStyledButton("Calculate Load Parameters");
        loadButtonPanel.add(calculateLoadButton);
        loadInputPanel.add(loadButtonPanel, BorderLayout.CENTER);

        // Results area
        loadResultsArea = new JTextArea(5, 20);
        JScrollPane loadScrollPane = new JScrollPane(loadResultsArea);
        loadInputPanel.add(loadScrollPane, BorderLayout.SOUTH);

        mainPanel.add(loadInputPanel);
        add(mainPanel, BorderLayout.CENTER);

        // Set dropdown action listener for diagram update
        lineTypeDropdown.addActionListener(e -> updateDiagram());

        setVisible(true);
    }

    // ================== GETTER METHODS ================== //
    public double getDim1() { 
        return getInputValue(dim1Field, 0.0);
    }
    
    public double getDim2() { 
        return getInputValue(dim2Field, 0.0); 
    }
    
    public double getZLReal() { 
        return getInputValue(zlRealField, 0.0); 
    }
    
    public double getZLImag() { 
        return getInputValue(zlImagField, 0.0); 
    }
    
    public double getD() { 
        return getInputValue(dField, 0.0); 
    }

    public double getSigmaC() { 
        return getInputValue(sigmaCField, 5.8e7); // Default for copper
    }

    public double getFrequency() { 
        return getInputValue(freqField, 1e9); // Default to 1 GHz
    }

    public double getEpsilonR() { 
        return getInputValue(epsilonRField, 1.0); // Default to air permittivity
    }

    public double getSigma() { 
        return getInputValue(sigmaField, 0.0); // Default to 0 conductivity
    }

    
    public void setBasicResults(String results) { 
        basicResultsArea.setText(results); 
    }

    public void setLoadResults(String results) { 
        loadResultsArea.setText(results); 
    }


    // ================== INPUT HANDLING HELPER ================== //
    
    private double getInputValue(JTextField field, double defaultValue) {
        try {
            String text = field.getText().trim();
            return text.isEmpty() ? defaultValue : Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    // ================== MAIN METHOD ================== //
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TransmissionLineGUI gui = new TransmissionLineGUI();
            new TransmissionLineListener(gui); // Attach listener to GUI
        });
    }

    // ================== IMAGES METHODS ================== //
    private void updateDiagram() {
        String selectedType = (String) lineTypeDropdown.getSelectedItem();
        String imagePath = "images/";

        switch (selectedType) {
            case "Coaxial":
                imagePath += "coaxial.png";
                break;
            case "TwoWire":
                imagePath += "twowire.png";
                break;
            case "ParallelPlate":
                imagePath += "parallelplate.png";
                break;
        }

        diagramLabel.setIcon(new ImageIcon(imagePath));
    }

    private void addFieldPair(JPanel panel, String labelText, JTextField textField) {
        panel.add(new JLabel(labelText));
        panel.add(textField);
    }

    private JButton createStyledButton(String text) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(250, 45));
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setBackground(new Color(240, 240, 240));
        return button;
    }

    // Getters for GUI elements
    public String getSelectedLineType() { return (String) lineTypeDropdown.getSelectedItem(); }
    public JButton getCalculateBasicButton() { return calculateBasicButton; }
    public JButton getCalculateLoadButton() { return calculateLoadButton; }
}
