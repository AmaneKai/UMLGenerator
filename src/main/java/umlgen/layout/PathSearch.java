package umlgen.layout;

import java.util.*;

import lombok.*;

/** Finds the best path between two boxes with an A* search over cells and headings. */
@RequiredArgsConstructor
class PathSearch {
    /** Without crossings, a line may be this many times longer than the gap between its boxes. */
    static final double MOST_DETOUR = 2;
    /** Added to that, since boxes close together may still need to go around something. */
    static final int EXTRA_LENGTH = 300;

    // The cost of one step is 1.
    private static final int BEND_COST = 4;
    private static final int CROSSING_COST = 25;
    /** Only used with crossings. Without them the lines are spread out enough already. */
    private static final int BESIDE_LINE_COST = 1;

    private static final int UNREACHED = Integer.MAX_VALUE;
    private static final int NONE = -1;
    private static final Heading[] HEADINGS = Heading.values();

    private final RoutingGrid grid;
    private final boolean mayCross;

    /** @param estimate the cost so far plus the least it can still take */
    private record Step(long estimate, int state, int cost) {}

    /** Returns no points if there is no path. */
    List<Point> find(List<Port> from, List<Port> to, double gap, Rect target) {
        if (from.isEmpty() || to.isEmpty())
            return List.of();

        if (!mayCross && !ReachabilityCheck.areConnected(grid, from, to))
            return List.of();

        return new Search(from, to, target, highestCost(gap)).run();
    }

    private double highestCost(double gap) {
        if (mayCross)
            return Double.MAX_VALUE;

        return (MOST_DETOUR * gap + EXTRA_LENGTH) / RoutingGrid.SPACING - 2 * Port.STUB;
    }

    /** The data of one search. A state is a cell together with the heading a line has there. */
    private class Search {
        private final int[] costs;
        private final int[] previous;
        private final Map<Integer, Port> starts = new HashMap<>();
        private final Map<Integer, Port> goals = new HashMap<>();
        /** A quick check that spares most cells the slower lookup in the goals. */
        private final BitSet goalCells = new BitSet();
        private final PriorityQueue<Step> open =
                new PriorityQueue<>(Comparator.comparingLong(Step::estimate));
        private final Rect target;
        private final double highestCost;

        Search(List<Port> from, List<Port> to, Rect target, double highestCost) {
            this.target = target;
            this.highestCost = highestCost;
            costs = new int[Math.multiplyExact(grid.cellCount(), HEADINGS.length)];
            previous = new int[costs.length];
            Arrays.fill(costs, UNREACHED);
            for (Port port : to) {
                goalCells.set(stubEnd(port));
                goals.put(state(stubEnd(port), port.out().opposite()), port);
            }

            for (Port port : from) {
                int state = state(stubEnd(port), port.out());
                starts.put(state, port);
                reach(state, NONE, 0);
            }
        }

        List<Point> run() {
            while (!open.isEmpty()) {
                Step step = open.poll();
                int state = step.state();
                boolean isOutdated = step.cost() > costs[state];
                if (isOutdated)
                    continue;

                if (goalCells.get(cell(state)) && goals.containsKey(state))
                    return pathTo(state);

                for (Heading heading : HEADINGS)
                    continueFrom(state, heading);
            }

            return List.of();
        }

        private void continueFrom(int state, Heading heading) {
            int cell = cell(state);
            Heading current = heading(state);
            boolean bends = heading != current;
            if (heading == current.opposite() || bends && grid.hasLine(cell))
                return;

            int column = grid.column(cell) + heading.getDx();
            int row = grid.row(cell) + heading.getDy();
            if (!grid.isOnPage(column, row))
                return;

            int next = grid.cell(column, row);
            if (!isFree(next, heading))
                return;

            int cost = costs[state] + stepCost(next, heading) + (bends ? BEND_COST : 0);
            if (cost + leastCostFrom(next) > highestCost)
                return;

            int nextState = state(next, heading);
            if (cost < costs[nextState])
                reach(nextState, state, cost);
        }

        private void reach(int state, int from, int cost) {
            costs[state] = cost;
            previous[state] = from;
            open.add(new Step((long) cost + leastCostFrom(cell(state)), state, cost));
        }

        /** Never too high, so the first path that reaches a goal is the best one. */
        private int leastCostFrom(int cell) {
            int column = grid.column(cell);
            int row = grid.row(cell);
            int dx = Math.max(RoutingGrid.toCell(target.x()) - column,
                    column - RoutingGrid.toCell(target.right()));
            int dy = Math.max(RoutingGrid.toCell(target.y()) - row,
                    row - RoutingGrid.toCell(target.bottom()));
            return Math.max(0, Math.max(0, dx) + Math.max(0, dy) - Port.STUB);
        }

        private List<Point> pathTo(int goal) {
            Deque<Point> points = new ArrayDeque<>();
            points.addFirst(goals.get(goal).edge());
            int state = goal;
            while (previous[state] != NONE) {
                int before = previous[state];
                // A change of heading happens at the cell before.
                if (heading(before) != heading(state))
                    points.addFirst(point(cell(before)));

                state = before;
            }

            points.addFirst(starts.get(state).edge());
            return List.copyOf(points);
        }
    }

    private boolean isFree(int cell, Heading heading) {
        if (grid.isNearBox(cell) || grid.hasParallelLine(cell, heading))
            return false;

        return mayCross || !grid.hasLine(cell);
    }

    private int stepCost(int cell, Heading heading) {
        if (!mayCross)
            return 1;

        return 1 + (grid.hasCrossingLine(cell, heading) ? CROSSING_COST : 0)
                + (grid.isBesideLine(cell, heading) ? BESIDE_LINE_COST : 0);
    }

    private int stubEnd(Port port) {
        return grid.cell(port.stubColumn(), port.stubRow());
    }

    private Point point(int cell) {
        return RoutingGrid.toPoint(grid.column(cell), grid.row(cell));
    }

    private static int state(int cell, Heading heading) {
        return cell * HEADINGS.length + heading.ordinal();
    }

    private static int cell(int state) {
        return state / HEADINGS.length;
    }

    private static Heading heading(int state) {
        return HEADINGS[state % HEADINGS.length];
    }
}
