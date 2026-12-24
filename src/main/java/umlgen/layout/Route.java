package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/**
 * Where a line runs.
 *
 * @param label place of the text on the middle of the line, or null
 * @param end   place of the text at the end of the line, or null
 * @param joins whether it ends on another line of the same trunk, instead of at a box
 */
public record Route(List<Point> points, Rect label, Rect end, boolean joins) {
    public Route(List<Point> points, Rect label, Rect end) {
        this(points, label, end, false);
    }

    public Route {
        points = List.copyOf(points);
        if (points.size() < 2)
            throw new IllegalArgumentException("a line needs two ends: " + points);
    }

    Route movedBy(Point way) {
        return new Route(points.stream()
                .map(point -> new Point(point.x() + way.x(), point.y() + way.y())).toList(),
                label == null ? null : label.movedBy(way),
                end == null ? null : end.movedBy(way), joins);
    }

    static List<Segment> segments(List<Point> points) {
        return IntStream.range(1, points.size())
                .mapToObj(i -> new Segment(points.get(i - 1), points.get(i)))
                .toList();
    }

    List<Segment> segments() {
        return segments(points);
    }

    public double length() {
        return segments().stream().mapToDouble(Segment::length).sum();
    }

    /** The texts this line has. */
    Stream<Rect> texts() {
        return Stream.of(Optional.ofNullable(label), Optional.ofNullable(end))
                .flatMap(Optional::stream);
    }

    /** Where this line and the other one cross. */
    public List<Crossing> crossingsWith(Route other) {
        return segments().stream().flatMap(part -> other.segments().stream()
                .filter(part::crosses)
                .map(otherPart -> crossing(part, otherPart))).toList();
    }

    private static Crossing crossing(Segment part, Segment other) {
        return part.isHorizontal()
                ? new Crossing(new Point(other.left(), part.top()), true)
                : new Crossing(new Point(part.left(), other.top()), false);
    }

    /** @param isLevel whether this line is the horizontal one there */
    public record Crossing(Point place, boolean isLevel) {}
}
