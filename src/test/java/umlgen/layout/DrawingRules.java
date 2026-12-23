package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import lombok.experimental.*;

/**
 * Checks that nothing overlaps, crosses or is diagonal. Written without the geometry of the layout
 * code, so that a mistake there does not hide itself.
 */
@UtilityClass
class DrawingRules {
    private static final double TOLERANCE = 0.01;
    /** Parallel lines closer than this look like one. */
    private static final double SAME_LINE = 1;
    /** Just under the two grid steps lines have to stay away from boxes. */
    private static final double SPACE_AROUND_BOXES = 19;

    static void check(Layout layout, String context) {
        List<Rect> solid = new ArrayList<>(layout.boxes());
        layout.routes().stream().map(Route::label).filter(Objects::nonNull).forEach(solid::add);
        layout.routes().stream().map(Route::end).filter(Objects::nonNull).forEach(solid::add);

        checkBoxesAndTexts(solid, layout, context);
        List<List<Rect>> lines = new ArrayList<>();
        for (Route route : layout.routes()) {
            List<Rect> parts = straightParts(route, context);
            checkRunsFree(parts, route, solid, context);
            lines.add(parts);
        }
        for (int i = 0; i < lines.size(); i++) {
            for (int j = i + 1; j < lines.size(); j++) {
                checkApart(lines.get(i), lines.get(j), context);
            }
        }
    }

    private static void checkBoxesAndTexts(List<Rect> solid, Layout layout, String context) {
        for (int i = 0; i < solid.size(); i++) {
            Rect rect = solid.get(i);
            boolean isOnPage = rect.x() >= 0 && rect.y() >= 0
                    && rect.x() + rect.width() <= layout.width() + TOLERANCE
                    && rect.y() + rect.height() <= layout.height() + TOLERANCE;
            assertTrue(isOnPage, context + ": outside the page");
            for (int j = i + 1; j < solid.size(); j++) {
                assertFalse(overlap(rect, solid.get(j)), context + ": boxes or labels overlap");
            }
        }
    }

    private static List<Rect> straightParts(Route route, String context) {
        List<Rect> parts = new ArrayList<>();
        for (int i = 1; i < route.points().size(); i++) {
            Point start = route.points().get(i - 1);
            Point end = route.points().get(i);
            double width = Math.abs(start.x() - end.x());
            double height = Math.abs(start.y() - end.y());
            assertTrue(width < TOLERANCE || height < TOLERANCE,
                    context + ": diagonal line " + start + " to " + end);
            parts.add(new Rect(Math.min(start.x(), end.x()), Math.min(start.y(), end.y()),
                    width, height));
        }
        return parts;
    }

    private static void checkRunsFree(List<Rect> parts, Route route, List<Rect> solid,
                                      String context) {
        for (Rect rect : solid) {
            // A label sits on its own line.
            if (rect == route.label()) continue;
            for (Rect part : parts) {
                assertFalse(overlap(part, rect), context + ": line runs through a box or label");
            }
        }
    }

    private static void checkApart(List<Rect> line, List<Rect> other, String context) {
        for (Rect part : line) {
            for (Rect otherPart : other) {
                assertFalse(runTogether(part, otherPart),
                        context + ": lines on top of each other " + part + " " + otherPart);
                assertFalse(overlap(part, otherPart),
                        context + ": lines cross " + part + " " + otherPart);
            }
        }
    }

    /** Only the first and last part of a line may come close to a box. */
    static void checkSpaceAroundBoxes(Layout layout, String context) {
        for (Route route : layout.routes()) {
            List<Rect> parts = straightParts(route, context);
            if (parts.size() <= 2) continue;
            for (Rect part : parts.subList(1, parts.size() - 1)) {
                checkSpace(part, layout.boxes(), context);
            }
        }
    }

    private static void checkSpace(Rect part, List<Rect> boxes, String context) {
        for (Rect box : boxes) {
            Rect surroundings = new Rect(box.x() - SPACE_AROUND_BOXES, box.y() - SPACE_AROUND_BOXES,
                    box.width() + 2 * SPACE_AROUND_BOXES, box.height() + 2 * SPACE_AROUND_BOXES);
            assertFalse(overlap(part, surroundings), context + ": line runs too close to a box");
        }
    }

    private static boolean overlap(Rect first, Rect second) {
        return first.x() + first.width() > second.x() + TOLERANCE
                && second.x() + second.width() > first.x() + TOLERANCE
                && first.y() + first.height() > second.y() + TOLERANCE
                && second.y() + second.height() > first.y() + TOLERANCE;
    }

    /** Whether two parts are parallel and share more than a point. */
    private static boolean runTogether(Rect part, Rect other) {
        boolean areHorizontal = part.height() < TOLERANCE && other.height() < TOLERANCE;
        boolean areVertical = part.width() < TOLERANCE && other.width() < TOLERANCE;
        double sharedWidth = shared(part.x(), part.width(), other.x(), other.width());
        double sharedHeight = shared(part.y(), part.height(), other.y(), other.height());
        boolean shareRow = Math.abs(part.y() - other.y()) < SAME_LINE && sharedWidth > TOLERANCE;
        boolean shareColumn = Math.abs(part.x() - other.x()) < SAME_LINE
                && sharedHeight > TOLERANCE;
        return areHorizontal && shareRow || areVertical && shareColumn;
    }

    private static double shared(double start, double length,
                                 double otherStart, double otherLength) {
        return Math.min(start + length, otherStart + otherLength) - Math.max(start, otherStart);
    }
}
