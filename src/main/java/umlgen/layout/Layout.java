package umlgen.layout;

import java.util.*;

/**
 * A finished layout. Boxes and routes are in the same order as the input. Boxes may be larger than
 * asked, to fit their lines.
 */
public record Layout(double width, double height, List<Rect> boxes, List<Route> routes) {
    /** Empty space around everything on the page. */
    static final int PAGE_MARGIN = 60;

    public Layout {
        boxes = List.copyOf(boxes);
        routes = List.copyOf(routes);
    }
}
