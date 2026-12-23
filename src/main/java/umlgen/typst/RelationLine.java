package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.*;

import umlgen.layout.*;
import umlgen.model.*;

/** The line of one relation, with its arrowhead or diamond and its texts. */
@RequiredArgsConstructor
class RelationLine {
    // These have to match TypstTemplate.
    private static final double TEXT_SIZE = 7.5;
    private static final double TEXT_HEIGHT = 12;
    private static final double TEXT_PADDING = 4;

    private static final double TRIANGLE_LENGTH = 11;
    private static final double TRIANGLE_HALF = 6;
    private static final double ARROW_LENGTH = 8;
    private static final double ARROW_HALF = 4.5;
    private static final double DIAMOND_LENGTH = 16;
    private static final double DIAMOND_HALF = 4.5;

    private final Relation relation;

    /** Parents go above their children, and a class goes above the classes it holds or uses. */
    Line line() {
        Size label = label().isEmpty() ? null : textSize(label());
        Size end = relation.multiplicity() == null ? null
                : textSize(relation.multiplicity().toString());
        String from = relation.from().value();
        String to = relation.to().value();
        return relation.kind().isToParent()
                ? new Line(to, from, label, end) : new Line(from, to, label, end);
    }

    private String label() {
        return switch (relation.kind()) {
            case INHERITANCE -> "Extends";
            case DEPENDENCY -> "Use";
            default -> "";
        };
    }

    private static Size textSize(String text) {
        double width = Math.ceil(DiagramFont.REGULAR.width(text, TEXT_SIZE)) + TEXT_PADDING;
        return new Size(width, TEXT_HEIGHT);
    }

    /** @param others the lines this one may have to jump over */
    String typst(Route route, List<List<Point>> others) {
        List<Point> points = new ArrayList<>(route.points());
        // Drawn towards the parent, where the arrowhead goes.
        if (relation.kind().isToParent()) Collections.reverse(points);

        boolean isDashed = relation.kind() == Relation.Kind.IMPLEMENTATION
                || relation.kind() == Relation.Kind.DEPENDENCY;
        String dash = isDashed ? "dashed: true, " : "";
        return "#edge(" + dash + LinePath.of(points, others) + ")\n" + symbol(points)
                + text(route.label(), label())
                + text(route.end(), Objects.toString(relation.multiplicity(), ""));
    }

    private String symbol(List<Point> points) {
        Point start = points.get(0);
        Point afterStart = points.get(1);
        Point end = points.get(points.size() - 1);
        Point beforeEnd = points.get(points.size() - 2);
        return switch (relation.kind()) {
            case INHERITANCE, IMPLEMENTATION ->
                    "#shape(" + head(end, beforeEnd, TRIANGLE_LENGTH, TRIANGLE_HALF) + ")\n";
            case ASSOCIATION, DEPENDENCY ->
                    "#arrow(" + head(end, beforeEnd, ARROW_LENGTH, ARROW_HALF) + ")\n";
            case AGGREGATION -> "#shape(" + diamond(start, afterStart) + ")\n";
            case COMPOSITION -> "#shape(fill: ink, " + diamond(start, afterStart) + ")\n";
        };
    }

    /** One side, the tip, and the other side of an arrowhead. */
    private static String head(Point tip, Point from, double length, double half) {
        return TypstCode.points(List.of(offset(tip, from, length, half), tip,
                offset(tip, from, length, -half)));
    }

    private static String diamond(Point tip, Point towards) {
        return TypstCode.points(List.of(tip,
                offset(tip, towards, DIAMOND_LENGTH / 2, DIAMOND_HALF),
                offset(tip, towards, DIAMOND_LENGTH, 0),
                offset(tip, towards, DIAMOND_LENGTH / 2, -DIAMOND_HALF)));
    }

    /** The point some distance along a horizontal or vertical line, moved sideways. */
    private static Point offset(Point start, Point towards, double along, double sideways) {
        // Rounded first, so that tiny differences do not count as a direction.
        double dx = Math.signum(Math.rint(towards.x() - start.x()));
        double dy = Math.signum(Math.rint(towards.y() - start.y()));
        return new Point(start.x() + dx * along - dy * sideways,
                start.y() + dy * along + dx * sideways);
    }

    private static String text(Rect place, String text) {
        if (place == null) return "";
        String position = Stream.of(place.x(), place.y(), place.width())
                .map(TypstCode::length).collect(Collectors.joining(", "));
        return "#label(" + position + ", " + TypstCode.string(text) + ")\n";
    }
}
