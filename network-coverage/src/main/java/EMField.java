/** The E-field (V/m) and H-field (A/m) at one point, as phasor vectors in global coordinates. */
public class EMField {
    public static final EMField ZERO = new EMField(ComplexVector.ZERO, ComplexVector.ZERO);

    private final ComplexVector eField;
    private final ComplexVector hField;

    public EMField(ComplexVector eField, ComplexVector hField) {
        this.eField = eField;
        this.hField = hField;
    }

    public ComplexVector getEField() { return eField; }
    public ComplexVector getHField() { return hField; }

    public EMField add(EMField other) {
        return new EMField(eField.add(other.eField), hField.add(other.hField));
    }

    @Override
    public String toString() {
        return "  E (V/m)  x: " + eField.x + "   y: " + eField.y + "   z: " + eField.z + "\n"
            + "  H (A/m)  x: " + hField.x + "   y: " + hField.y + "   z: " + hField.z;
    }
}
