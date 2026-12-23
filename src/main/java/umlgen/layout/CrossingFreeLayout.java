package umlgen.layout;

import java.util.*;

import lombok.experimental.*;

/** Draws as many lines as possible without any of them crossing. */
@UtilityClass
public class CrossingFreeLayout {
    /** Looser placements leave more room for lines, tighter ones make a smaller page. */
    private static final List<Double> REST_DISTANCES = List.of(420.0, 240.0);
    /** How many placements get their lines drawn, for each gap between boxes. */
    private static final int ROUTED_PER_GAP = 4;

    /**
     * @param priorities one for each line
     * @param starts     more of them take longer; other ones give another layout
     */
    public static RoutingAttempt layout(LayoutInput input, List<LinePriority> priorities,
                                        RandomStarts starts) {
        if (priorities.size() != input.lines().size())
            throw new IllegalArgumentException("every line needs a priority");

        BoxGraph graph = new BoxGraph(input);
        PlacementFinder finder = new PlacementFinder(graph);
        PlacementRouter router = new PlacementRouter(graph, priorities);
        RandomStarts startsEach = starts.withCount(
                Math.max(1, starts.count() / REST_DISTANCES.size()));
        List<Placement> placements = REST_DISTANCES.stream()
                .map(rest -> finder.find(startsEach, ROUTED_PER_GAP, rest))
                .flatMap(List::stream)
                .toList();

        RoutingAttempt best = placements.parallelStream()
                .map(router::route)
                .min(Comparator.<RoutingAttempt>comparingInt(attempt -> attempt.missing().size())
                        .thenComparingDouble(attempt -> attempt.layout().area()))
                .orElseThrow();
        return best.isComplete() ? new LayoutTightener(graph, finder, router).tighten(best) : best;
    }
}
