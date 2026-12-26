import java.util.List;

public class InterpolationUtils {

    /**
     * Linear interpolation. Values outside the data use the nearest end point.
     * @param xList x values, sorted from smallest to largest
     */
    public static double linearInterpolation(List<Double> xList, List<Double> yList, double x) {
        if (xList.isEmpty()) throw new IllegalArgumentException("There are no data points to interpolate.");
        int last = xList.size() - 1;
        if (x <= xList.get(0)) return yList.get(0);
        if (x >= xList.get(last)) return yList.get(last);

        int i = 0;
        while (x > xList.get(i + 1)) i++;
        double x0 = xList.get(i), x1 = xList.get(i + 1);
        double y0 = yList.get(i), y1 = yList.get(i + 1);
        return y0 + (y1 - y0) * (x - x0) / (x1 - x0);
    }
}
