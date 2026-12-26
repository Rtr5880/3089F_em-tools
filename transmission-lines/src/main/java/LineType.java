/** The types of line in the app, with the names of the two sizes each one needs. */
public enum LineType {
    COAXIAL("Coaxial", "Inner radius a (mm)", "Outer radius b (mm)", "1", "3.35"),
    TWO_WIRE("Two-wire", "Wire diameter d (mm)", "Distance between centres D (mm)", "2", "20"),
    PARALLEL_PLATE("Parallel-plate", "Plate width w (mm)", "Distance between plates h (mm)", "10", "1"),
    MICROSTRIP("Microstrip", "Track width w (mm)", "Substrate height h (mm)", "3", "1.6");

    private final String label;
    public final String firstSize, secondSize;       // Input labels
    public final String firstExample, secondExample; // Starting values

    LineType(String label, String firstSize, String secondSize, String firstExample, String secondExample) {
        this.label = label;
        this.firstSize = firstSize;
        this.secondSize = secondSize;
        this.firstExample = firstExample;
        this.secondExample = secondExample;
    }

    /** Sizes are in metres. */
    public TxLineCalculator create(Materials materials, double first, double second) {
        switch (this) {
            case COAXIAL: return new Coaxial(materials, first, second);
            case TWO_WIRE: return new TwoWire(materials, first, second);
            case PARALLEL_PLATE: return new ParallelPlate(materials, first, second);
            default: return new Microstrip(materials, first, second);
        }
    }

    @Override
    public String toString() { return label; }
}
