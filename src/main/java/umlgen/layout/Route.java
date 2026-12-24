package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/**
 * Where a line runs.
 *
 * @param label place of the text on the middle of the line, or null
 * @param end   place of the text at the end of the line, or null
 */
public record Route(List<Point> points, Rect label, Rect end) {
    public Route {
        points = List.copyOf(points);
        if (points.size() < 2)
            throw new IllegalArgumentException("a line needs two ends: " + points);
    }

    Route movedBy(Point way) {
        return new Route(points.stream()
                .map(point -> new Point(point.x() + way.x(), point.y() + way.y())).toList(),
                label == null ? null : label.movedBy(way), end == null ? null : end.movedBy(way));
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

    /** How often this line and the other one cross. */
    public int crossingsWith(Route other) {
        return (int) segments().stream().mapToLong(segment -> other.segments().stream()
                .filter(segment::crosses).count()).sum();
    }

    /** The texts this line has. */
    Stream<Rect> texts() {
        return Stream.of(Optional.ofNullable(label), Optional.ofNullable(end))
                .flatMap(Optional::stream);
    }
}
