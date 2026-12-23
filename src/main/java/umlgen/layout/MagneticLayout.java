package umlgen.layout;

import java.util.*;

import lombok.experimental.*;

/** Places related boxes in groups and lets the lines cross. */
@UtilityClass
class MagneticLayout {
    static final double REST_DISTANCE = 420;
    /** How many placements get their lines drawn, for each gap between boxes. */
    static final int ROUTED_PER_GAP = 4;
    /** Bigger ones make boxes larger, so they are only used if the lines do not fit. */
    static final List<Integer> EDGE_SPACES = List.of(3, 6, 12);
    private static final int MOST_STARTS = 32;
    /** Large diagrams get fewer starts, to keep the time reasonable. */
    private static final int BOXES_TIMES_STARTS = 3000;

    /** The best results, or none if the lines never fit. */
    static List<Layout> layouts(LayoutInput input) {
        int affordable = BOXES_TIMES_STARTS / Math.max(1, input.boxes().size());
        return layouts(input, Math.max(ROUTED_PER_GAP, Math.min(MOST_STARTS, affordable)));
    }

    static List<Layout> layouts(LayoutInput input, int starts) {
        for (int edgeSpace : EDGE_SPACES) {
            List<Layout> layouts = layouts(new BoxGraph(input, edgeSpace), starts);
            if (!layouts.isEmpty())
                return layouts;
        }

        return List.of();
    }

    private static List<Layout> layouts(BoxGraph graph, int starts) {
        List<LinePriority> samePriority =
                Collections.nCopies(graph.lineCount(), LinePriority.IMPORTANT);
        PlacementRouter router = new PlacementRouter(graph, samePriority, true);
        return new PlacementFinder(graph)
                .find(new RandomStarts(0, starts), ROUTED_PER_GAP, REST_DISTANCE)
                .parallelStream()
                .map(router::route)
                .filter(RoutingAttempt::isComplete)
                .map(RoutingAttempt::layout)
                .toList();
    }
}
