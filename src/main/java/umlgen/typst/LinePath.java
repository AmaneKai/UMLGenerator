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
        if (points.isEmpty())
            throw new IllegalArgumentException("a line without points");

        List<String> parts = new ArrayList<>(List.of(move(points.get(0))));
        for (int i = 1; i < points.size(); i++) {
            Point start = points.get(i - 1);
            Point end = points.get(i);
            gaps.stream().filter(gap -> isBetween(gap, start, end))
                    .sorted(Comparator.comparingDouble(gap -> distance(start, gap)))
                    .forEach(gap -> parts.addAll(interruption(start, end, gap)));
            parts.add(line(end));
        }
        return String.join(", ", parts);
    }

    private static boolean isBetween(Point point, Point start, Point end) {
        double detour = distance(start, point) + distance(point, end) - distance(start, end);
        return detour < TOLERANCE;
    }

    /** Ends the line just before the gap, and continues it just after. */
    private static List<String> interruption(Point start, Point end, Point gap) {
        double length = distance(start, end);
        double at = distance(start, gap);
        return List.of(line(between(start, end, Math.max(0, at - HALF_GAP) / length)),
                move(between(start, end, Math.min(length, at + HALF_GAP) / length)));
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
