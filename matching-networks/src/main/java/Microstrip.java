/** Microstrip formulas (Hammerstad, as given in Pozar section 3.8). */
public final class Microstrip {
    private Microstrip() { }

    /** Effective permittivity of a track with the given width to height ratio. */
    public static double effectivePermittivity(double widthToHeight, double er) {
        return (er + 1) / 2 + (er - 1) / (2 * Math.sqrt(1 + 12 / widthToHeight));
    }

    /** Characteristic impedance of a track with the given width to height ratio. */
    public static double impedance(double widthToHeight, double er) {
        double u = widthToHeight;
        double sqrtEe = Math.sqrt(effectivePermittivity(u, er));
        if (u <= 1) return 60 / sqrtEe * Math.log(8 / u + u / 4);
        return 120 * Math.PI / (sqrtEe * (u + 1.393 + 0.667 * Math.log(u + 1.444)));
    }

    /**
     * Track width (m) that gives impedance z. Impedance always falls as the track gets wider,
     * so the answer is found by repeatedly halving the search range.
     */
    public static double width(double z, double er, double height) {
        if (!(er >= 1)) throw new IllegalArgumentException("The relative permittivity must be 1 or more.");
        if (!(height > 0)) throw new IllegalArgumentException("The substrate height must be greater than 0.");
        double low = 1e-3, high = 1e3;
        if (z > impedance(low, er) || z < impedance(high, er)) {
            throw new IllegalArgumentException(String.format(java.util.Locale.US,
                "A %.1f Ω microstrip line can't be made on this substrate.", z));
        }
        for (int i = 0; i < 200; i++) {
            double middle = Math.sqrt(low * high);
            if (impedance(middle, er) > z) low = middle; else high = middle;
        }
        return Math.sqrt(low * high) * height;
    }

    /** Speed of a wave (m/s) on a track that has impedance z. */
    public static double velocity(double z, double er, double height) {
        return RF.SPEED_OF_LIGHT / Math.sqrt(effectivePermittivity(width(z, er, height) / height, er));
    }
}
