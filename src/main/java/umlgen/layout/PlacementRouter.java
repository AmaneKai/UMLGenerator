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

    /** Empty if the rule said to give up. */
    Optional<RoutingAttempt> route(Placement placement, GiveUpRule rule) {
        List<Rect> boxes = placement.boxes();
        double width = boxes.stream().mapToDouble(Rect::right).max().orElse(0)
                + PlacementFinder.PAGE_MARGIN;
        double height = boxes.stream().mapToDouble(Rect::bottom).max().orElse(0)
                + PlacementFinder.PAGE_MARGIN;
        double leastLength = width + height + IntStream.range(0, graph.lineCount())
                .mapToDouble(line -> gap(boxes, line)).sum();
        if (rule.isHopeless(0, leastLength))
            return Optional.empty();

        LineRouter router = new LineRouter(new RoutingGrid(width, height, boxes));
        List<Integer> missing = new ArrayList<>();
        int missingCost = 0;
        Route[] routes = new Route[graph.lineCount()];
        for (int line : drawingOrder(boxes)) {
            routes[line] = router.route(boxes.get(graph.from(line)), boxes.get(graph.to(line)),
                    graph.line(line));
            if (routes[line] == null) {
                missing.add(line);
                missingCost += priorities.get(line).getCost();
            } else {
                leastLength += routes[line].length() - gap(boxes, line);
            }

            if (rule.isHopeless(missingCost, leastLength))
                return Optional.empty();
        }

        Layout layout = new Layout(width, height, boxes, Arrays.asList(routes));
        return Optional.of(new RoutingAttempt(layout, missing, missingCost));
    }

    /** No line between the two boxes can be shorter than this. */
    private double gap(List<Rect> boxes, int line) {
        return boxes.get(graph.from(line)).gapTo(boxes.get(graph.to(line)));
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
