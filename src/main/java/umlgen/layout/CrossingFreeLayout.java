package umlgen.layout;

import java.util.*;
import java.util.concurrent.atomic.*;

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
        BoxGraph graph = new BoxGraph(input);
        PlacementFinder finder = new PlacementFinder(graph);
        RandomStarts startsEach = starts.withCount(
                Math.max(1, starts.count() / REST_DISTANCES.size()));
        return best(graph, priorities, finder, REST_DISTANCES.stream()
                .map(rest -> finder.find(startsEach, ROUTED_PER_GAP, rest))
                .flatMap(List::stream)
                .toList());
    }

    /**
     * Much faster than starting over, and lines that did fit before most likely still do.
     *
     * @param earlier a layout of the same boxes, which may have had other sizes and lines
     */
    public static RoutingAttempt layoutNear(LayoutInput input, List<LinePriority> priorities,
                                            Layout earlier) {
        if (earlier.boxes().size() != input.boxes().size())
            throw new IllegalArgumentException("the earlier layout has other boxes");

        BoxGraph graph = new BoxGraph(input);
        PlacementFinder finder = new PlacementFinder(graph);
        return best(graph, priorities, finder, finder.near(earlier));
    }

    private static RoutingAttempt best(BoxGraph graph, List<LinePriority> priorities,
                                       PlacementFinder finder, List<Placement> placements) {
        if (priorities.size() != graph.lineCount())
            throw new IllegalArgumentException("every line needs a priority");

        PlacementRouter router = new PlacementRouter(graph, priorities);
        AtomicInteger lowestCost = new AtomicInteger(Integer.MAX_VALUE);
        GiveUpRule rule = (missingCost, length) -> missingCost > lowestCost.get();
        RoutingAttempt best = placements.parallelStream()
                .map(placement -> router.route(placement, rule))
                .flatMap(Optional::stream)
                .peek(attempt -> lowestCost.accumulateAndGet(attempt.missingCost(), Math::min))
                .min(Comparator.<RoutingAttempt>comparingInt(RoutingAttempt::missingCost)
                        .thenComparingDouble(attempt -> attempt.layout().area()))
                .orElseThrow();
        return best.isComplete() ? new LayoutTightener(graph, finder, router).tighten(best) : best;
    }
}
