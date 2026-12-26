import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class FileReaderUtils {

        public static RadiationPattern readRadiationPattern(String filename) {
        RadiationPattern pattern = new RadiationPattern();
        boolean isVPol = true; // Default to V-pol for legacy files

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            boolean headerRead = false;
            boolean dataHeaderSkipped = false;

            while ((line = br.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty() || line.startsWith("%")) continue;

                if (!headerRead) {
                    if (line.startsWith("f")) {
                        pattern.setFrequency(Double.parseDouble(line.split("=")[1].trim()));
                    } else if (line.startsWith("directivity")) {
                        pattern.setDirectivity(Double.parseDouble(line.split("=")[1].trim()));
                        headerRead = true;
                    }
                } else {
                    if (!dataHeaderSkipped && line.equalsIgnoreCase("theta, F")) {
                        dataHeaderSkipped = true;
                        continue;
                    }

                    String[] parts = line.split("\\s*,\\s*");
                    if (parts.length == 2) {
                        double theta = Double.parseDouble(parts[0]);
                        double F = Double.parseDouble(parts[1]);
                        
                        // Add to both polarizations (assuming single-pol data in file)
                        pattern.addDataPoint(theta, F, true);  // V-pol
                        pattern.addDataPoint(theta, F, false); // H-pol (same as V-pol)
                    }
                }
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
        return pattern;
    
    }

    public static Geometry readGeometry(String filename) {
        Geometry geometry = new Geometry();

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            boolean headerRead = false;
            boolean dataHeaderSkipped = false; // Flag to skip "x, z" line

            while ((line = br.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty() || line.startsWith("%")) {
                    continue;
                }

                if (!headerRead) {
                    if (line.startsWith("Antenna_x")) {
                        String[] parts = line.split("=");
                        double x = Double.parseDouble(parts[1].trim());
                        geometry.setAntennaPosition(x, geometry.getAntennaY(), geometry.getAntennaZ());
                    } else if (line.startsWith("Antenna_y")) {
                        String[] parts = line.split("=");
                        double y = Double.parseDouble(parts[1].trim());
                        geometry.setAntennaPosition(geometry.getAntennaX(), y, geometry.getAntennaZ());
                    } else if (line.startsWith("Antenna_z")) {
                        String[] parts = line.split("=");
                        double z = Double.parseDouble(parts[1].trim());
                        geometry.setAntennaPosition(geometry.getAntennaX(), geometry.getAntennaY(), z);
                    } else if (line.startsWith("soil_sigma")) {
                        String[] parts = line.split("=");
                        geometry.setSoilProperties(
                            Double.parseDouble(parts[1].trim()),
                            geometry.getSoilEpsilonR(),
                            geometry.getSoilMuR()
                        );
                    } else if (line.startsWith("soil_epsilon_r")) {
                        String[] parts = line.split("=");
                        geometry.setSoilProperties(
                            geometry.getSoilSigma(),
                            Double.parseDouble(parts[1].trim()),
                            geometry.getSoilMuR()
                        );
                    } else if (line.startsWith("soil_mu_r")) {
                        String[] parts = line.split("=");
                        geometry.setSoilProperties(
                            geometry.getSoilSigma(),
                            geometry.getSoilEpsilonR(),
                            Double.parseDouble(parts[1].trim())
                        );
                        headerRead = true;
                    }
                } else {
                    // Skip the "x, z" header line
                    if (!dataHeaderSkipped) {
                        if (line.equalsIgnoreCase("x, z")) {
                            dataHeaderSkipped = true;
                            continue;
                        }
                    }

                    // Parse data points
                    String[] parts = line.split("\\s*,\\s*"); // Handles spaces around commas
                    if (parts.length == 2) {
                        try {
                            double x = Double.parseDouble(parts[0].trim());
                            double z = Double.parseDouble(parts[1].trim());
                            geometry.addPoint(x, z);
                        } catch (NumberFormatException e) {
                            System.err.println("Error parsing line: " + line);
                            throw e;
                        }
                    }
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return geometry;
    }
}