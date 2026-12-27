package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.*;

import umlgen.layout.*;
import umlgen.model.*;

/** The line of one relation, with its arrowhead or diamond and its texts. */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
class RelationLine {
    // These have to match TypstTemplate.
    private static final String USE = "«use»";
    private static final double TEXT_SIZE = 7.5;
    private static final double TEXT_HEIGHT = 12;
    private static final double TEXT_PADDING = 4;

    private static final double TRIANGLE_LENGTH = 11;
    private static final double TRIANGLE_HALF = 6;
    private static final double ARROW_LENGTH = 8;
    private static final double ARROW_HALF = 4.5;
    private static final double DIAMOND_LENGTH = 16;
    private static final double DIAMOND_HALF = 4.5;
    private static final double TOLERANCE = 0.01;

    @Getter
    private final Relation relation;
    /** The small box the line leads to, or null for the class itself. */
    private final String copyId;

    static RelationLine toClass(Relation relation) {
        return new RelationLine(relation, null);
    }

    static RelationLine toCopy(Relation relation, @NonNull String copyId) {
        return new RelationLine(relation, copyId);
    }

    Line line() {
        Size label = isUse() ? textSize(USE) : null;
        String from = relation.from().value();
        if (isBranch())
            return new Line(copyId, from, label, null, "copies used by " + from);

        Size end = relation.multiplicity() == null ? null
                : textSize(relation.multiplicity().toString());
        String to = copyId == null ? relation.to().value() : copyId;
        return new Line(from, to, label, end, trunk());
    }

    private boolean isUse() {
        return relation.kind() == Relation.Kind.DEPENDENCY;
    }

    /**
     * UML lets one "use" line branch out to several classes. Lines can only join at their end, so
     * such a line runs from the copy to the class that uses it.
     */
    private boolean isBranch() {
        return isUse() && copyId != null;
    }

    /** UML also lets several classes share an arrowhead, but not where they hold the other one. */
    private String trunk() {
        boolean isLoop = relation.from().equals(relation.to());
        if (isLoop || copyId != null || relation.kind().holdsOther())
            return null;

        return relation.kind() + " " + relation.to();
    }

    /** Of two lines that cross, the weaker one is interrupted. */
    int strength() {
        if (relation.kind().isToParent())
            return 2;

        return relation.kind().holdsOther() ? 1 : 0;
    }

    private static Size textSize(String text) {
        double width = Math.ceil(DiagramFont.REGULAR.width(text, TEXT_SIZE)) + TEXT_PADDING;
        return new Size(width, TEXT_HEIGHT);
    }

    /** @param gaps where another line crosses this one */
    String typst(Route route, List<Point> gaps) {
        List<Point> points = new ArrayList<>(route.points());
        if (isBranch())
            Collections.reverse(points);
        // Otherwise the arrowhead is already there, on the line that this one joins.
        boolean hasSymbol = isBranch() || !route.joins();
        boolean isDashed = isUse() || relation.kind() == Relation.Kind.IMPLEMENTATION;
        return "#edge(" + (isDashed ? "dashed: true, " : "") + LinePath.of(points, gaps) + ")\n"
                + (hasSymbol ? symbol(points) : "") + text(route.label(), USE)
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
        double rawX = towards.x() - start.x();
        double rawY = towards.y() - start.y();
        double dx = Math.abs(rawX) < TOLERANCE ? 0 : Math.signum(rawX);
        double dy = Math.abs(rawY) < TOLERANCE ? 0 : Math.signum(rawY);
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
