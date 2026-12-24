package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/** The centers of all boxes, by number. Owned by whoever created it, and only changed by them. */
record Centers(double[] x, double[] y) {
    Centers copy() {
        return new Centers(x.clone(), y.clone());
    }

    /** The boxes on the grid, with this much empty space to the left and at the top. */
    List<Rect> toBoxes(BoxGraph graph, double space) {
        double left = IntStream.range(0, x.length)
                .mapToDouble(box -> x[box] - graph.width(box) / 2).min().orElse(0);
        double top = IntStream.range(0, y.length)
                .mapToDouble(box -> y[box] - graph.height(box) / 2).min().orElse(0);
        return IntStream.range(0, x.length)
                .mapToObj(box -> new Rect(
                        RoutingGrid.roundUp(x[box] - graph.width(box) / 2 - left) + space,
                        RoutingGrid.roundUp(y[box] - graph.height(box) / 2 - top) + space,
                        graph.width(box), graph.height(box)))
                .toList();
    }
}
