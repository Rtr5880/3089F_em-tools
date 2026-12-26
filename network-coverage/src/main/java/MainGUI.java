import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainGUI extends JFrame {
    private RadiationPattern pattern;
    private Geometry geometry;
    
    private JTextField nriFileField;
    private JTextField geoFileField;
    private JTextField txPowerVField;
    private JTextField txPowerHField;
    private JTextField phaseShiftField;
    private JTextField rxXField;
    private JTextField rxZField;
    private JTextField maxBouncesField;
    private JTextArea outputArea;
    
    public MainGUI() {
        setTitle("Network Coverage Calculator");
        setSize(800, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        initComponents();
    }
    
    private void initComponents() {
        // Create main container
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        // Create top panel for file selection
        JPanel filePanel = createFilePanel();
        
        // Create center panel for inputs
        JPanel inputPanel = createInputPanel();
        
        // Create bottom panel for output
        JPanel outputPanel = createOutputPanel();
        
        // Create button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton calculateButton = new JButton("Calculate Fields");
        calculateButton.addActionListener(e -> calculateFields());
        calculateButton.setFont(new Font("Arial", Font.BOLD, 14));
        calculateButton.setPreferredSize(new Dimension(200, 40));
        buttonPanel.add(calculateButton);
        
        // Add components to main panel
        mainPanel.add(filePanel, BorderLayout.NORTH);
        mainPanel.add(inputPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        // Create tabbed pane
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Input Parameters", mainPanel);
        tabbedPane.addTab("Output Results", outputPanel);
        
        add(tabbedPane);
    }
    
    private JPanel createFilePanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
        panel.setBorder(new TitledBorder("File Selection"));
        
        // Antenna Pattern File
        JLabel nriLabel = new JLabel("Antenna Pattern File:");
        nriFileField = new JTextField();
        nriFileField.setEditable(false);
        JButton nriBrowseButton = new JButton("Browse");
        nriBrowseButton.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("NRI Files", "nri"));
            int returnVal = fc.showOpenDialog(this);
            if (returnVal == JFileChooser.APPROVE_OPTION) {
                File file = fc.getSelectedFile();
                nriFileField.setText(file.getAbsolutePath());
                pattern = FileReaderUtils.readRadiationPattern(file.getAbsolutePath());
                if (pattern != null) {
                    appendOutput("Loaded antenna pattern file: " + file.getName());
                    appendOutput("Frequency: " + pattern.getFrequency()/1e9 + " GHz");
                    appendOutput("Directivity: " + pattern.getDirectivity());
                }
            }
        });
        
        // Geometry File
        JLabel geoLabel = new JLabel("Geometry File:");
        geoFileField = new JTextField();
        geoFileField.setEditable(false);
        JButton geoBrowseButton = new JButton("Browse");
        geoBrowseButton.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("GEO Files", "geo"));
            int returnVal = fc.showOpenDialog(this);
            if (returnVal == JFileChooser.APPROVE_OPTION) {
                File file = fc.getSelectedFile();
                geoFileField.setText(file.getAbsolutePath());
                geometry = FileReaderUtils.readGeometry(file.getAbsolutePath());
                if (geometry != null) {
                    appendOutput("Loaded geometry file: " + file.getName());
                    appendOutput("Antenna Position: (" + geometry.getAntennaX() + 
                               ", " + geometry.getAntennaZ() + ")");
                    appendOutput("Soil Properties: σ=" + geometry.getSoilSigma() + 
                               ", ε_r=" + geometry.getSoilEpsilonR() + 
                               ", μ_r=" + geometry.getSoilMuR());
                }
            }
        });
        
        // Add components to panel
        panel.add(nriLabel);
        panel.add(createFilePanelRow(nriFileField, nriBrowseButton));
        panel.add(geoLabel);
        panel.add(createFilePanelRow(geoFileField, geoBrowseButton));
        
        return panel;
    }
    
    private JPanel createFilePanelRow(JTextField field, JButton button) {
        JPanel rowPanel = new JPanel(new BorderLayout(5, 5));
        rowPanel.add(field, BorderLayout.CENTER);
        rowPanel.add(button, BorderLayout.EAST);
        return rowPanel;
    }
    
    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
        panel.setBorder(new TitledBorder("Input Parameters"));
        
        // Transmit Power
        panel.add(new JLabel("V Pol Power (W):"));
        txPowerVField = new JTextField("");
        panel.add(txPowerVField);
        
        panel.add(new JLabel("H Pol Power (W):"));
        txPowerHField = new JTextField("");
        panel.add(txPowerHField);
        
        // Phase Shift
        panel.add(new JLabel("H Pol Phase Shift (degrees):"));
        phaseShiftField = new JTextField("");
        panel.add(phaseShiftField);
        
        // Receiver Coordinates
        panel.add(new JLabel("Receiver X (m):"));
        rxXField = new JTextField("");
        panel.add(rxXField);
        
        panel.add(new JLabel("Receiver Z (m):"));
        rxZField = new JTextField("");
        panel.add(rxZField);
        
        // Max Bounces
        panel.add(new JLabel("Max Bounces:"));
        maxBouncesField = new JTextField("");
        panel.add(maxBouncesField);
        
        return panel;
    }
    
    private JPanel createOutputPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        
        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setBorder(new TitledBorder("Calculation Results"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void appendOutput(String text) {
        outputArea.append(text + "\n");
    }
    
    private void calculateFields() {
        // Validate inputs
        if (pattern == null || geometry == null) {
            appendOutput("Error: Please load both antenna pattern and geometry files first.");
            return;
        }
        
        try {
            // Get user inputs
            double txPowerV = Double.parseDouble(txPowerVField.getText());
            double txPowerH = Double.parseDouble(txPowerHField.getText());
            double phaseShift = Double.parseDouble(phaseShiftField.getText());
            double rxX = Double.parseDouble(rxXField.getText());
            double rxZ = Double.parseDouble(rxZField.getText());
            int maxBounces = Integer.parseInt(maxBouncesField.getText());
            
            // Find reflection points
            List<ReflectionPoint> reflectionPoints = geometry.findAllReflectionPoints(
                geometry.getAntennaX(),
                -geometry.getAntennaZ(),  // image transmitter Z
                rxX,
                rxZ,
                maxBounces
            );
            
            // Convert to PlotUtils multi-bounce path format
            List<List<double[]>> reflPathsList = new ArrayList<>();
            for (ReflectionPoint rp : reflectionPoints) {
                List<double[]> path = new ArrayList<>();
                path.add(new double[]{rp.getFirstX(), rp.getFirstZ()});
                if (rp.getIntermediatePoints() != null) {
                    for (double[] inter : rp.getIntermediatePoints()) {
                        path.add(inter);
                    }
                }
                path.add(new double[]{rp.getLastX(), rp.getLastZ()});
                reflPathsList.add(path);
            }
            
            // Calculate all field components
            List<EMField> allFields = EMFieldCalculator.calculateAllFieldComponents(
                txPowerV,
                txPowerH,
                phaseShift,
                pattern,
                geometry,
                geometry.getAntennaX(),
                geometry.getAntennaZ(),
                rxX,
                rxZ,
                maxBounces
            );
            
            // Display results
            appendOutput("\n=== Field Components ===");
            String[] labels = {
                "Direct V-pol", "Direct H-pol",
                "Total Reflected V-pol", "Total Reflected H-pol"
            };
            for (int i = 0; i < allFields.size(); i++) {
                EMField field = allFields.get(i);
                appendOutput(String.format("%s E: %s | H: %s",
                    labels[i],
                    field.getEField().toString(),
                    field.getHField().toString()));
            }
            
            // Calculate and display total field
            EMField total = EMFieldCalculator.calculateTotalField(allFields);
            appendOutput("\n=== Total Field ===");
            appendOutput("E: " + total.getEField().toString());
            appendOutput("H: " + total.getHField().toString());
            
            // Time-domain expression
            appendOutput("\n=== Time-Domain ===");
            String timeExpr = EMFieldCalculator.phasorToTimeDomain(
                total.getEField(),
                pattern.getFrequency()
            );
            appendOutput("E(t): " + timeExpr);
            
            // Show visualizations
            PlotUtils.plotAntennaPattern(pattern);
            PlotUtils.plotGroundProfileWithPaths(
                geometry,
                geometry.getAntennaX(), geometry.getAntennaZ(),
                rxX, rxZ,
                reflPathsList
            );
            
        } catch (NumberFormatException e) {
            appendOutput("Error: Please enter valid numbers for all input fields.");
        } catch (Exception e) {
            appendOutput("Error during calculation: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Set system look and feel
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            MainGUI gui = new MainGUI();
            gui.setVisible(true);
        });
    }
}