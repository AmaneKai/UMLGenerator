package umlgen.typst;

import java.util.*;

import lombok.experimental.*;

import umlgen.layout.*;

/** Turns a route into Typst curve commands, with a small jump over each line it crosses. */
@UtilityClass
class LinePath {
    /** Half the width of a jump. */
    private static final double JUMP = 4;
    /** Control points this high make a cubic curve that is as high as a half circle. */
    private static final double JUMP_HEIGHT = JUMP * 4 / 3;
    private static final double TOLERANCE = 0.01;

    /** @param others the lines this one may cross; only horizontal parts jump, so one line does */
    static String of(List<Point> points, List<List<Point>> others) {
        if (points.isEmpty()) throw new IllegalArgumentException("a line without points");
        List<String> commands = new ArrayList<>();
        commands.add("curve.move(" + TypstCode.point(points.get(0)) + ")");
        for (int i = 1; i < points.size(); i++) {
            Point start = points.get(i - 1);
            Point end = points.get(i);
            double direction = Math.signum(end.x() - start.x());
            for (double x : jumps(start, end, others)) {
                addJump(commands, new Point(x, start.y()), direction * JUMP);
            }
            commands.add("curve.line(" + TypstCode.point(end) + ")");
        }
        return String.join(", ", commands);
    }

    private static void addJump(List<String> commands, Point middle, double halfWidth) {
        double before = middle.x() - halfWidth;
        double after = middle.x() + halfWidth;
        double top = middle.y() - JUMP_HEIGHT;
        List<Point> curve = List.of(new Point(before, top), new Point(after, top),
                new Point(after, middle.y()));
        commands.add("curve.line(" + TypstCode.point(new Point(before, middle.y())) + ")");
        commands.add("curve.cubic(" + TypstCode.points(curve) + ")");
    }

    /** Where the part from start to end needs to jump, in drawing order. */
    private static List<Double> jumps(Point start, Point end, List<List<Point>> others) {
        if (Math.abs(start.y() - end.y()) > TOLERANCE) return List.of();
        double min = Math.min(start.x(), end.x()) + JUMP;
        double max = Math.max(start.x(), end.x()) - JUMP;
        Comparator<Double> drawingOrder = end.x() > start.x()
                ? Comparator.naturalOrder() : Comparator.reverseOrder();
        return spaced(others.stream()
                .flatMap(other -> crossings(start.y(), other).stream())
                .filter(x -> x >= min && x <= max)
                .sorted(drawingOrder)
                .toList());
    }

    /** Where a line crosses the given height. */
    private static List<Double> crossings(double y, List<Point> line) {
        List<Double> crossings = new ArrayList<>();
        for (int i = 1; i < line.size(); i++) {
            Point start = line.get(i - 1);
            Point end = line.get(i);
            boolean isVertical = Math.abs(start.x() - end.x()) < TOLERANCE;
            boolean reachesAcross = y > Math.min(start.y(), end.y())
                    && y < Math.max(start.y(), end.y());
            if (isVertical && reachesAcross) crossings.add(end.x());
        }
        return crossings;
    }

    /** Leaves out jumps that would overlap the one before. */
    private static List<Double> spaced(List<Double> sorted) {
        List<Double> spaced = new ArrayList<>();
        for (double x : sorted) {
            boolean isFirst = spaced.isEmpty();
            if (isFirst || Math.abs(x - spaced.get(spaced.size() - 1)) >= 2 * JUMP) spaced.add(x);
        }
        return spaced;
    }
}
