package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

/** Takes away the empty space at the bottom of boxes that need less room than they got. */
@UtilityClass
public class BoxTrimmer {
    /** Space between the lowest line on the side of a box and its corner. */
    private static final double BELOW_LINES = RoutingGrid.SPACING;

    /** @param needed the same boxes with the sizes they need, in the same order */
    public static Layout trim(Layout layout, List<Box> needed) {
        if (needed.size() != layout.boxes().size())
            throw new IllegalArgumentException("the layout has other boxes");

        List<Point> ends = layout.routes().stream().map(Route::points)
                .flatMap(points -> Stream.of(points.get(0), points.get(points.size() - 1)))
                .toList();
        List<Rect> boxes = IntStream.range(0, needed.size())
                .mapToObj(i -> trim(layout.boxes().get(i), needed.get(i).size(), ends)).toList();
        return new Layout(layout.width(), layout.height(), boxes, layout.routes());
    }

    private static Rect trim(Rect box, Size needed, List<Point> lineEnds) {
        double lowestLine = lineEnds.stream().filter(end -> isOnEdge(end, box))
                .mapToDouble(Point::y).max().orElse(box.y());
        double height = Math.max(RoutingGrid.roundUp(needed.height()),
                lowestLine + BELOW_LINES - box.y());
        // A line at the bottom would no longer reach the box.
        return height >= box.height() ? box
                : new Rect(box.x(), box.y(), box.width(), height);
    }

    private static boolean isOnEdge(Point point, Rect box) {
        return point.x() >= box.x() && point.x() <= box.right()
                && point.y() >= box.y() && point.y() <= box.bottom();
    }
}
