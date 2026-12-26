import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads antenna pattern (.nri) and geometry (.geo) files.
 * Both have "name = value" lines, then two columns of numbers. Anything after a % is a comment.
 */
public class FileReaderUtils {

    private interface PointHandler { void add(double first, double second); }

    public static RadiationPattern readRadiationPattern(String filename) throws IOException {
        RadiationPattern pattern = new RadiationPattern();
        Map<String, Double> values = read(filename, (theta, f) -> {
            if (f < 0 || f > 1.001) {
                throw new IllegalArgumentException("F must be between 0 and 1. Is the pattern normalised and not in dB?");
            }
            pattern.addDataPoint(theta, f);
        });
        if (pattern.getTheta().size() < 2) throw new IOException("The antenna file needs at least two pattern points.");
        pattern.setFrequency(required(values, "f"));
        pattern.setDirectivity(required(values, "directivity"));
        return pattern;
    }

    public static Geometry readGeometry(String filename) throws IOException {
        Geometry geometry = new Geometry();
        Map<String, Double> values = read(filename, geometry::addPoint);
        if (geometry.getXList().size() < 2) throw new IOException("The geometry file needs at least two ground points.");
        geometry.setAntennaPosition(required(values, "antenna_x"), values.getOrDefault("antenna_y", 0.0),
            required(values, "antenna_z"));
        geometry.setSoilProperties(required(values, "soil_sigma"), required(values, "soil_epsilon_r"),
            required(values, "soil_mu_r"));
        return geometry;
    }

    private static double required(Map<String, Double> values, String name) throws IOException {
        Double value = values.get(name);
        if (value == null) throw new IOException("The file has no \"" + name + "\" value.");
        return value;
    }

    private static Map<String, Double> read(String filename, PointHandler points) throws IOException {
        Map<String, Double> values = new HashMap<>();
        if (!Files.isRegularFile(Path.of(filename))) throw new IOException("Can't find the file " + filename);
        // ISO-8859-1 never fails on unusual characters in comments
        List<String> lines = Files.readAllLines(Path.of(filename), StandardCharsets.ISO_8859_1);
        boolean dataStarted = false;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).split("%", 2)[0].trim();
            if (line.isEmpty()) continue;
            try {
                if (line.contains("=")) {
                    String[] parts = line.split("=", 2);
                    values.put(parts[0].trim().toLowerCase(Locale.ROOT), Double.parseDouble(parts[1].trim()));
                    continue;
                }
                String[] parts = line.split("[,;\\s]+");
                if (!dataStarted && !isNumber(parts[0])) continue; // Column headings, such as "theta, F"
                dataStarted = true;
                if (parts.length != 2) throw new IllegalArgumentException("Expected two numbers.");
                points.add(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
            } catch (IllegalArgumentException e) {
                throw new IOException("Problem on line " + (i + 1) + ", \"" + line + "\": " + e.getMessage());
            }
        }
        return values;
    }

    private static boolean isNumber(String text) {
        try {
            Double.parseDouble(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
