/** A vector of phasors in the global (x, y, z) coordinate system. */
public class ComplexVector {
    public static final ComplexVector ZERO = new ComplexVector(Phasor.ZERO, Phasor.ZERO, Phasor.ZERO);

    public final Phasor x, y, z;

    public ComplexVector(Phasor x, Phasor y, Phasor z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** A real direction multiplied by a phasor. */
    public static ComplexVector of(double[] direction, Phasor amplitude) {
        return new ComplexVector(amplitude.scale(direction[0]), amplitude.scale(direction[1]), amplitude.scale(direction[2]));
    }

    public ComplexVector add(ComplexVector other) {
        return new ComplexVector(x.add(other.x), y.add(other.y), z.add(other.z));
    }

    public ComplexVector scale(double factor) {
        return new ComplexVector(x.scale(factor), y.scale(factor), z.scale(factor));
    }

    public ComplexVector multiply(Phasor factor) {
        return new ComplexVector(x.multiply(factor), y.multiply(factor), z.multiply(factor));
    }

    public Phasor dot(double[] v) {
        return x.scale(v[0]).add(y.scale(v[1])).add(z.scale(v[2]));
    }

    /** Cross product (real vector) x (this vector). */
    public ComplexVector crossedBy(double[] a) {
        return new ComplexVector(
            z.scale(a[1]).minus(y.scale(a[2])),
            x.scale(a[2]).minus(z.scale(a[0])),
            y.scale(a[0]).minus(x.scale(a[1]))
        );
    }

    /** Square root of |x|² + |y|² + |z|². */
    public double getMagnitude() {
        return Math.sqrt(square(x) + square(y) + square(z));
    }

    private static double square(Phasor p) {
        return p.getReal() * p.getReal() + p.getImag() * p.getImag();
    }
}
