import java.util.ArrayList;
import java.util.List;

public class RadiationPattern {
    private double frequency; // in Hz
    private double directivity;
    private List<Double> thetaVPol;  // Vertical polarization angles (degrees)
    private List<Double> fVPol;      // Vertical polarization F values
    private List<Double> thetaHPol;  // Horizontal polarization angles (degrees)
    private List<Double> fHPol;      // Horizontal polarization F values

    public RadiationPattern() {
        thetaVPol = new ArrayList<>();
        fVPol = new ArrayList<>();
        thetaHPol = new ArrayList<>();
        fHPol = new ArrayList<>();
    }

    public void setFrequency(double frequency) {
        this.frequency = frequency;
    }

    public void setDirectivity(double directivity) {
        this.directivity = directivity;
    }

    // Add data point for specific polarization
    public void addDataPoint(double theta, double f, boolean isVPol) {
        if (isVPol) {
            thetaVPol.add(theta);
            fVPol.add(f);
        } else {
            thetaHPol.add(theta);
            fHPol.add(f);
        }
    }

    // Getters
    public double getFrequency() { return frequency; }
    public double getDirectivity() { return directivity; }

    public List<Double> getThetaVPol() { return thetaVPol; }
    public List<Double> getFVPol() { return fVPol; }
    public List<Double> getThetaHPol() { return thetaHPol; }
    public List<Double> getFHPol() { return fHPol; }
    

    // Interpolate F value for specified polarization
    public double interpolateF(double theta, boolean isVPol) {
        if (isVPol) {
            return InterpolationUtils.linearInterpolation(thetaVPol, fVPol, theta);
        } else {
            return InterpolationUtils.linearInterpolation(thetaHPol, fHPol, theta);
        }
    }

    // Maintain backward compatibility (if needed)
    @Deprecated
    public void addDataPoint(double theta, double f) {
        addDataPoint(theta, f, true);  // Default to V-pol for old code
    }

    @Deprecated
    public double interpolateF(double theta) {
        return interpolateF(theta, true);  // Default to V-pol
    }
}