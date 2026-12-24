package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

/**
 * Takes out empty space between boxes and lines. Nothing changes its order from left to right or
 * from top to bottom, so no line can start to cross another one.
 */
@UtilityClass
public class LayoutCompactor {
    /** Each one can make room for the next. */
    private static final int ROUNDS = 4;

    /** @param content the boxes and lines of the layout, in the same order */
    public static Layout compact(Layout layout, LayoutInput content) {
        if (layout.boxes().size() != content.boxes().size()
                || layout.routes().size() != content.lines().size())
            throw new IllegalArgumentException("the layout has other boxes or lines");

        Layout current = layout;
        for (int round = 0; round < ROUNDS; round++) {
            Layout narrower = new WidthCompactor(new LayoutParts(current, content)).compact();
            Layout turned = turned(narrower);
            current = turned(new WidthCompactor(new LayoutParts(turned, content)).compact());
        }
        return current;
    }

    /** With rows and columns swapped, so that the height can be treated like the width. */
    private static Layout turned(Layout layout) {
        return new Layout(layout.height(), layout.width(),
                layout.boxes().stream().map(LayoutCompactor::turned).toList(),
                layout.routes().stream().map(LayoutCompactor::turned).toList());
    }

    private static Route turned(Route route) {
        List<Point> points = route.points().stream()
                .map(point -> new Point(point.y(), point.x())).collect(Collectors.toList());
        return new Route(points, turned(route.label()), turned(route.end()), route.joins());
    }

    private static Rect turned(Rect rect) {
        return rect == null ? null : new Rect(rect.y(), rect.x(), rect.height(), rect.width());
    }
}
