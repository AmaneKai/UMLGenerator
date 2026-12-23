package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/** Finds promising places for boxes by letting them settle from many random starts. */
class PlacementFinder {
    /** Space between boxes. Tight ones look better but do not always leave room for the lines. */
    static final List<Integer> GAPS = List.of(80, 110, 150);
    static final int PAGE_MARGIN = 60;
    private static final double PULL_STRENGTH = 0.003;
    private static final double[] NEAR_STRENGTHS = {0, 0.0003, 0.001, 0.003};
    /** Added to the crossings, so that the page size also counts when there are few. */
    private static final int BASE_CROSSINGS = 20;

    private final BoxGraph graph;
    private final MagneticField field;

    PlacementFinder(BoxGraph graph) {
        this.graph = graph;
        this.field = new MagneticField(graph);
    }

    /** The most promising placements for each gap. */
    List<Placement> find(RandomStarts starts, int perGap, double restDistance) {
        List<Centers> settled = starts.seeds().parallel()
                .mapToObj(seed -> field.settle(new Random(seed), restDistance))
                .toList();
        return GAPS.stream()
                .flatMap(gap -> best(settled, gap, perGap))
                .toList();
    }

    /** Keeps the boxes about where they are, and only makes room for changed sizes. */
    List<Placement> near(Layout earlier) {
        Centers centers = Centers.of(earlier);
        return GAPS.stream()
                .flatMap(gap -> Arrays.stream(NEAR_STRENGTHS)
                        .mapToObj(strength -> pulledTogether(centers, gap, strength)))
                .toList();
    }

    private Stream<Placement> best(List<Centers> settled, int gap, int limit) {
        return settled.parallelStream()
                .map(centers -> pulledTogether(centers, gap, PULL_STRENGTH))
                .sorted(Comparator.comparingDouble(Placement::score))
                .limit(limit);
    }

    Placement pulledTogether(Centers centers, int gap, double pullStrength) {
        return onPage(field.separate(centers, gap, pullStrength));
    }

    /** Moves everything to the top left of the page. */
    Placement onPage(Centers centers) {
        double left = IntStream.range(0, graph.boxCount())
                .mapToDouble(box -> centers.x()[box] - graph.width(box) / 2).min().orElse(0);
        double top = IntStream.range(0, graph.boxCount())
                .mapToDouble(box -> centers.y()[box] - graph.height(box) / 2).min().orElse(0);

        List<Rect> boxes = new ArrayList<>();
        for (int box = 0; box < graph.boxCount(); box++) {
            double x = centers.x()[box] - graph.width(box) / 2 - left;
            double y = centers.y()[box] - graph.height(box) / 2 - top;
            boxes.add(new Rect(RoutingGrid.roundUp(x) + PAGE_MARGIN,
                    RoutingGrid.roundUp(y) + PAGE_MARGIN, graph.width(box), graph.height(box)));
        }
        return new Placement(List.copyOf(boxes), score(boxes));
    }

    private double score(List<Rect> boxes) {
        double right = boxes.stream().mapToDouble(Rect::right).max().orElse(0);
        double bottom = boxes.stream().mapToDouble(Rect::bottom).max().orElse(0);
        return right * bottom * (straightCrossings(boxes) + BASE_CROSSINGS);
    }

    /** How often lines would cross if they were drawn straight, as a quick estimate. */
    private int straightCrossings(List<Rect> boxes) {
        List<Point> centers = boxes.stream()
                .map(box -> new Point(box.x() + box.width() / 2, box.y() + box.height() / 2))
                .toList();
        int crossings = 0;
        for (int line = 0; line < graph.lineCount(); line++) {
            for (int other = line + 1; other < graph.lineCount(); other++) {
                if (crossStraight(centers, line, other)) crossings++;
            }
        }
        return crossings;
    }

    private boolean crossStraight(List<Point> centers, int line, int other) {
        if (graph.isLoop(line) || graph.isLoop(other) || graph.shareBox(line, other))
            return false;

        Point from = centers.get(graph.from(line));
        Point to = centers.get(graph.to(line));
        Point otherFrom = centers.get(graph.from(other));
        Point otherTo = centers.get(graph.to(other));
        return turnsLeft(from, to, otherFrom) != turnsLeft(from, to, otherTo)
                && turnsLeft(otherFrom, otherTo, from) != turnsLeft(otherFrom, otherTo, to);
    }

    private static boolean turnsLeft(Point start, Point middle, Point end) {
        return (middle.x() - start.x()) * (end.y() - start.y())
                > (middle.y() - start.y()) * (end.x() - start.x());
    }
}
