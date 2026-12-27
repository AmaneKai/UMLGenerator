package umlgen.typst;

import java.util.*;

import lombok.experimental.*;

import umlgen.layout.*;

/** Turns a route into Typst curve commands. */
@UtilityClass
class LinePath {
    /** Half the length that is left out where another line crosses. */
    private static final double HALF_GAP = 5;
    private static final double TOLERANCE = 0.01;

    /** @param gaps places on the line that stay empty */
    static String of(List<Point> points, List<Point> gaps) {
        if (points.size() < 2)
            throw new IllegalArgumentException("a line needs at least two points");

        List<String> parts = new ArrayList<>(List.of(move(points.get(0))));
        for (int i = 1; i < points.size(); i++) {
            Point start = points.get(i - 1);
            Point end = points.get(i);
            double length = distance(start, end);
            if (length < TOLERANCE)
                continue;

            List<double[]> merged = mergedGaps(start, end, length, gaps);
            for (double[] gap : merged) {
                parts.add(line(between(start, end, gap[0] / length)));
                parts.add(move(between(start, end, gap[1] / length)));
            }
            if (merged.isEmpty() || merged.get(merged.size() - 1)[1] < length)
                parts.add(line(end));
        }
        return String.join(", ", parts);
    }

    private static List<double[]> mergedGaps(Point start, Point end, double length,
                                             List<Point> gaps) {
        List<double[]> intervals = gaps.stream()
                .filter(gap -> isBetween(gap, start, end))
                .mapToDouble(gap -> distance(start, gap))
                .sorted()
                .mapToObj(at -> new double[]{Math.max(0, at - HALF_GAP),
                        Math.min(length, at + HALF_GAP)})
                .toList();
        List<double[]> merged = new ArrayList<>();
        for (double[] interval : intervals) {
            if (!merged.isEmpty() && interval[0] <= merged.get(merged.size() - 1)[1]) {
                double[] previous = merged.get(merged.size() - 1);
                previous[1] = Math.max(previous[1], interval[1]);
            } else {
                merged.add(interval);
            }
        }
        return merged;
    }

    private static boolean isBetween(Point point, Point start, Point end) {
        double detour = distance(start, point) + distance(point, end) - distance(start, end);
        return detour < TOLERANCE;
    }

    private static double distance(Point a, Point b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private static Point between(Point a, Point b, double part) {
        return new Point(a.x() + (b.x() - a.x()) * part, a.y() + (b.y() - a.y()) * part);
    }

    private static String move(Point point) {
        return "curve.move(" + TypstCode.point(point) + ")";
    }

    private static String line(Point point) {
        return "curve.line(" + TypstCode.point(point) + ")";
    }
}
