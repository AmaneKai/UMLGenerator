package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.*;

/** Draws the lines between boxes that have been placed. */
@RequiredArgsConstructor
class PlacementRouter {
    private final BoxGraph graph;
    /** One for each line. */
    private final List<LinePriority> priorities;
    private final boolean mayCross;

    RoutingAttempt route(Placement placement) {
        List<Rect> boxes = placement.boxes();
        double width = boxes.stream().mapToDouble(Rect::right).max().orElse(0)
                + PlacementFinder.PAGE_MARGIN;
        double height = boxes.stream().mapToDouble(Rect::bottom).max().orElse(0)
                + PlacementFinder.PAGE_MARGIN;
        LineRouter router = new LineRouter(new RoutingGrid(width, height, boxes), mayCross);

        List<Integer> missing = new ArrayList<>();
        Route[] routes = new Route[graph.lineCount()];
        for (int line : drawingOrder(boxes)) {
            routes[line] = router.route(boxes.get(graph.from(line)), boxes.get(graph.to(line)),
                    graph.line(line));
            if (routes[line] == null)
                missing.add(line);

            // With crossings allowed every line should fit, so this placement is of no use.
            if (mayCross && !missing.isEmpty())
                break;
        }

        Layout layout = new Layout(width, height, boxes, Arrays.asList(routes));
        return new RoutingAttempt(layout, missing);
    }

    /** Short lines have the least choice, so they go first. Loops have none at all. */
    private List<Integer> drawingOrder(List<Rect> boxes) {
        return IntStream.range(0, graph.lineCount()).boxed()
                .sorted(Comparator.<Integer, Boolean>comparing(line -> !graph.isLoop(line))
                        .thenComparing(priorities::get)
                        .thenComparingDouble(line -> boxes.get(graph.from(line))
                                .centerDistanceTo(boxes.get(graph.to(line)))))
                .toList();
    }
}
