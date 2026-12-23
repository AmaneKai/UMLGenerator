package umlgen.layout;

import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;

import lombok.*;

/** Moves boxes closer together, so that no line is longer than it has to be. */
@RequiredArgsConstructor
class LayoutTightener {
    private static final int MOST_ROUNDS = 60;
    /** Long lines tried in each round. */
    private static final int LINES_PER_ROUND = 12;
    private static final int TARGET_GAP = PlacementFinder.GAPS.get(0);
    private static final int SMALLEST_GAP = 60;
    private static final int LEAST_IMPROVEMENT = RoutingGrid.SPACING;
    /** More than adding up lengths in another order can change them. */
    private static final double ROUNDING = 0.001;
    private static final double[] PULL_STRENGTHS = {0.0003, 0.001, 0.003, 0.01};
    /** How much of the way to go, since the whole way may not leave room for other lines. */
    private static final double[] MOVE_PARTS = {1, 0.5, 0.25};

    private final BoxGraph graph;
    private final PlacementFinder finder;
    private final PlacementRouter router;

    /** Only keeps a move if every line still fits. */
    RoutingAttempt tighten(RoutingAttempt complete) {
        RoutingAttempt best = complete;
        for (int round = 0; round < MOST_ROUNDS; round++) {
            Optional<RoutingAttempt> better = improve(best.layout());
            if (better.isEmpty())
                break;

            best = better.get();
        }

        return best;
    }

    private Optional<RoutingAttempt> improve(Layout current) {
        double goal = totalLength(current) - LEAST_IMPROVEMENT;
        DoubleAccumulator shortest = new DoubleAccumulator(Math::min, goal);
        GiveUpRule rule = (missingCost, length) -> missingCost > 0
                || length > shortest.get() + ROUNDING;
        return Stream.concat(pulledTogether(current), reeledIn(current))
                .toList().parallelStream()
                .map(placement -> router.route(placement, rule))
                .flatMap(Optional::stream)
                .filter(attempt -> totalLength(attempt.layout()) < goal)
                .peek(attempt -> shortest.accumulate(totalLength(attempt.layout())))
                .min(Comparator.comparingDouble(attempt -> totalLength(attempt.layout())));
    }

    /** The length of all lines, plus the size of the page. */
    private static double totalLength(Layout layout) {
        double lines = layout.routes().stream().mapToDouble(Route::length).sum();
        return layout.width() + layout.height() + lines;
    }

    /** All boxes at once, by different amounts. */
    private Stream<Placement> pulledTogether(Layout current) {
        Centers centers = Centers.of(current);
        return Arrays.stream(PULL_STRENGTHS).boxed()
                .flatMap(strength -> PlacementFinder.GAPS.stream()
                        .map(gap -> finder.pulledTogether(centers, gap, strength)));
    }

    /** The boxes at one end of a long line, for each of the longest lines. */
    private Stream<Placement> reeledIn(Layout current) {
        return IntStream.range(0, graph.lineCount()).boxed()
                .filter(line -> gap(current, line) > TARGET_GAP)
                .sorted(Comparator.comparingDouble(line -> -gap(current, line)))
                .limit(LINES_PER_ROUND)
                .flatMap(line -> Stream.concat(
                        reelIn(current, graph.from(line), graph.to(line)),
                        reelIn(current, graph.to(line), graph.from(line))));
    }

    private double gap(Layout current, int line) {
        return current.boxes().get(graph.from(line)).gapTo(current.boxes().get(graph.to(line)));
    }

    /** Moves a box, with its branch, towards another one. */
    private Stream<Placement> reelIn(Layout current, int box, int target) {
        BitSet moving = branch(box, target);
        Rect start = current.boxes().get(box);
        Rect end = current.boxes().get(target);
        double dx = step(start.x(), start.right(), end.x(), end.right());
        double dy = step(start.y(), start.bottom(), end.y(), end.bottom());
        return Arrays.stream(MOVE_PARTS)
                .mapToObj(part -> moved(current, moving, dx * part, dy * part))
                .flatMap(Optional::stream);
    }

    /** How far to move along one axis to leave the target gap. */
    private static double step(double start, double end, double targetStart, double targetEnd) {
        double gapAfter = targetStart - end;
        if (gapAfter > TARGET_GAP)
            return gapAfter - TARGET_GAP;

        double gapBefore = start - targetEnd;
        return gapBefore > TARGET_GAP ? TARGET_GAP - gapBefore : 0;
    }

    /**
     * A box and everything that is only connected to the rest through the target, or just the box
     * if there is another connection.
     */
    private BitSet branch(int box, int target) {
        BitSet reached = new BitSet();
        Deque<Integer> open = new ArrayDeque<>(List.of(box));
        reached.set(box);

        while (!open.isEmpty()) {
            int current = open.poll();
            for (int line = 0; line < graph.lineCount(); line++) {
                int next = graph.otherEnd(line, current);
                boolean isCutLine = current == box && next == target;
                if (next < 0 || isCutLine || reached.get(next))
                    continue;

                reached.set(next);
                open.add(next);
            }
        }

        if (!reached.get(target))
            return reached;

        BitSet onlyBox = new BitSet();
        onlyBox.set(box);
        return onlyBox;
    }

    /** Empty if the moved boxes would come too close to the others. */
    private Optional<Placement> moved(Layout current, BitSet moving, double dx, double dy) {
        Centers centers = Centers.of(current);
        moving.stream().forEach(box -> {
            centers.x()[box] += dx;
            centers.y()[box] += dy;
        });
        boolean isTooClose = moving.stream().anyMatch(box -> IntStream.range(0, graph.boxCount())
                .anyMatch(other -> !moving.get(other) && areTooClose(centers, box, other)));
        return isTooClose ? Optional.empty() : Optional.of(finder.onPage(centers));
    }

    private boolean areTooClose(Centers centers, int box, int other) {
        double closestX = (graph.width(box) + graph.width(other)) / 2 + SMALLEST_GAP;
        double closestY = (graph.height(box) + graph.height(other)) / 2 + SMALLEST_GAP;
        return Math.abs(centers.x()[box] - centers.x()[other]) < closestX
                && Math.abs(centers.y()[box] - centers.y()[other]) < closestY;
    }
}
