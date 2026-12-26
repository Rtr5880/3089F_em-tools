import java.util.ArrayList;
import java.util.List;

public class EMFieldCalculator {
    private static final double ETA_0 = 377.0; // Free-space impedance (Ω)
    private static final double SPEED_OF_LIGHT = 3e8; // m/s

    //========================= Core Field Calculations =========================//

    public static List<EMField> calculateAllFieldComponents(
        double txPowerV,
        double txPowerH,
        double hPhaseShiftRad,
        RadiationPattern pattern,
        Geometry geometry,
        double txX, double txZ,
        double rxX, double rxZ,
        int maxBounces
    ) {
        List<EMField> fields = new ArrayList<>();

        // 1. Direct path fields (now include proper phase)
        fields.add(calculateDirectPathField(txPowerV, pattern, true, txX, txZ, rxX, rxZ));
        fields.add(applyPhaseShift(
            calculateDirectPathField(txPowerH, pattern, false, txX, txZ, rxX, rxZ),
            hPhaseShiftRad
        ));

        // 2. Multi-bounce reflected path fields
        List<EMField> reflectionsV = calculateAllReflections(
            txPowerV, pattern, geometry, true,
            txX, txZ, rxX, rxZ, maxBounces
        );
        EMField totalReflV = sumReflectedFields(reflectionsV);

        List<EMField> reflectionsH = calculateAllReflections(
            txPowerH, pattern, geometry, false,
            txX, txZ, rxX, rxZ, maxBounces
        );
        EMField totalReflH = sumReflectedFields(reflectionsH);
        totalReflH = applyPhaseShift(totalReflH, hPhaseShiftRad);

        fields.add(totalReflV);
        fields.add(totalReflH);

        return fields;
    }

    public static EMField calculateDirectPathField(
        double txPowerW,
        RadiationPattern pattern,
        boolean isVPol,
        double txX, double txZ,
        double rxX, double rxZ
    ) {
        double dx = rxX - txX, dz = rxZ - txZ;
        double distance = Math.hypot(dx, dz);
        double theta = normalizeAngle(Math.toDegrees(Math.atan2(dz, dx)));
        double thetaInterp = theta > 180 ? 360 - theta : theta;
        double fTheta = pattern.interpolateF(thetaInterp, isVPol);
        
        // Directivity is already linear (no conversion needed)
        double gainLinear = pattern.getDirectivity();
        
        double eMag = Math.sqrt(30 * txPowerW * gainLinear * fTheta) / distance;

        // FIXED: Added propagation phase calculation
        double k0 = 2 * Math.PI * pattern.getFrequency() / SPEED_OF_LIGHT;
        double phase = -k0 * distance;  // Propagation phase shift

        return new EMField(
            Phasor.fromMagnitudePhase(eMag, phase),
            Phasor.fromMagnitudePhase(eMag / ETA_0, phase)
        );
    }

    // Calculates reflected field for a given ReflectionPoint
    public static EMField calculateReflectedPathField(
        double txPowerW,
        RadiationPattern pattern,
        Geometry geometry,
        boolean isVPol,
        double txX, double txZ,
        double rxX, double rxZ,
        ReflectionPoint reflectionPoint
    ) {
        // Use FIRST reflection point for incident field and grazing angle
        double firstX = reflectionPoint.getFirstX();
        double firstZ = reflectionPoint.getFirstZ();
        
        // Use precomputed total path length
        double totalPath = reflectionPoint.getTotalPath();

        // 1. Incident field at FIRST reflection point
        double distToFirst = Math.hypot(firstX - txX, firstZ - txZ);
        double thetaReflDeg = normalizeAngle(Math.toDegrees(Math.atan2(firstZ - txZ, firstX - txX)));
        double thetaRI = thetaReflDeg > 180 ? 360 - thetaReflDeg : thetaReflDeg;
        double fThetaR = pattern.interpolateF(thetaRI, isVPol);
        
        // Directivity is already linear (no conversion needed)
        double gainLin = pattern.getDirectivity();
        double eMagInc = Math.sqrt(30 * txPowerW * gainLin * fThetaR) / distToFirst;

        // 2. Grazing angle at FIRST reflection point
        double slope = geometry.localSlope(firstX);
        double normAngle = Math.atan(slope);
        double rayAngle = Math.atan2(firstZ - txZ, firstX - txX);
        double incidence = Math.abs(rayAngle - normAngle);
        double grazingDeg = Math.toDegrees(Math.PI / 2 - incidence);

        // 3. Reflection coefficient (first bounce only)
        Phasor reflCoeff = ReflectionUtils.calculateReflectionCoefficient(
            pattern.getFrequency(),
            isVPol,
            geometry.getSoilSigma(),
            geometry.getSoilEpsilonR(),
            geometry.getSoilMuR(),
            grazingDeg
        );

        // 4. Total field at receiver
        double k0 = 2 * Math.PI * pattern.getFrequency() / SPEED_OF_LIGHT;
        Phasor eRefl = Phasor
            .fromMagnitudePhase(eMagInc, -k0 * totalPath)
            .multiply(reflCoeff);
        Phasor hRefl = eRefl.multiply(new Phasor(1.0 / ETA_0, 0));

        return new EMField(eRefl, hRefl);
    }

    public static List<EMField> calculateAllReflections(
        double txPowerW,
        RadiationPattern pattern,
        Geometry geometry,
        boolean isVPol,
        double txX, double txZ,
        double rxX, double rxZ,
        int maxBounces
    ) {
        List<ReflectionPoint> points = geometry.findAllReflectionPoints(
            txX, -txZ,
            rxX, rxZ,
            maxBounces
        );

        List<EMField> fields = new ArrayList<>();
        for (ReflectionPoint point : points) {
            fields.add(calculateReflectedPathField(
                txPowerW, pattern, geometry, isVPol,
                txX, txZ, rxX, rxZ, point
            ));
        }
        return fields;
    }

    // Helper to sum reflected fields
    private static EMField sumReflectedFields(List<EMField> reflections) {
        Phasor eTotal = new Phasor(0, 0);
        Phasor hTotal = new Phasor(0, 0);

        for (EMField refl : reflections) {
            eTotal = eTotal.add(refl.getEField());
            hTotal = hTotal.add(refl.getHField());
        }
        return new EMField(eTotal, hTotal);
    }

    public static String phasorToTimeDomain(Phasor phasor, double frequencyHz) {
        return String.format("%.3f cos(2π×%.3e t + %.3f)",
            phasor.getMagnitude(), frequencyHz, phasor.getPhaseRad());
    }

    // CORRECTED TOTAL FIELD CALCULATION (FIXED PHYSICS ERROR)
    public static EMField calculateTotalField(List<EMField> components) {
        // Combine V-pol components (direct + reflected)
        Phasor totalV = components.get(0).getEField().add(components.get(2).getEField());
        
        // Combine H-pol components (direct + reflected)
        Phasor totalH = components.get(1).getEField().add(components.get(3).getEField());
        
        // CORRECT orthogonal vector sum
        double realPart = totalV.getReal() + totalH.getReal();
        double imagPart = totalV.getImag() + totalH.getImag();
        double magTotal = Math.hypot(realPart, imagPart);
        double phaseTotal = Math.atan2(imagPart, realPart);
        
        // Create total E-field phasor
        Phasor eTotal = Phasor.fromMagnitudePhase(magTotal, phaseTotal);
        Phasor hTotal = new Phasor(eTotal.getReal() / ETA_0, eTotal.getImag() / ETA_0);
        
        return new EMField(eTotal, hTotal);
    }

    private static EMField applyPhaseShift(EMField field, double phaseShiftRad) {
        Phasor shiftedE = field.getEField().addPhase(phaseShiftRad);
        Phasor shiftedH = field.getHField().addPhase(phaseShiftRad);
        return new EMField(shiftedE, shiftedH);
    }

    private static double normalizeAngle(double thetaDeg) {
        return (thetaDeg < 0) ? thetaDeg + 360 : thetaDeg % 360;
    }
}