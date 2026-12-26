public class EMField {
    private Phasor eField;
    private Phasor hField;

    public EMField(Phasor eField, Phasor hField) {
        this.eField = eField;
        this.hField = hField;
    }

    public Phasor getEField() { return eField; }
    public Phasor getHField() { return hField; }

    // Add another EMField (phasor sum of E and H)
    public EMField add(EMField other) {
        return new EMField(
            this.eField.add(other.eField),
            this.hField.add(other.hField)
        );
    }

    @Override
    public String toString() {
        return String.format("[E: %s | H: %s]", 
            eField.toString().replace("V/m", "A/m"), 
            hField);
    }
}
