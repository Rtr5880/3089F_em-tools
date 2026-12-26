import java.util.List;

public class InterpolationUtils {

    /**
     * Performs linear interpolation for 1D data.
     * @param xList List of x values (must be sorted).
     * @param yList Corresponding y values.
     * @param x Target x to interpolate.
     * @return Interpolated y value.
     */
    public static double linearInterpolation(List<Double> xList, List<Double> yList, double x) {
        // Handle edge cases
        if (x <= xList.get(0)) {
            return yList.get(0);
        }
        if (x >= xList.get(xList.size() - 1)) {
            return yList.get(yList.size() - 1);
        }

        // Find the interval [x0, x1]
        for (int i = 0; i < xList.size() - 1; i++) {
            double x0 = xList.get(i);
            double x1 = xList.get(i + 1);

            if (x0 <= x && x <= x1) {
                double y0 = yList.get(i);
                double y1 = yList.get(i + 1);

                // Linear interpolation formula
                return y0 + (y1 - y0) * (x - x0) / (x1 - x0);
            }
        }

        // Should never reach here if input is valid
        throw new IllegalArgumentException("Interpolation failed for x=" + x);
    }
}
