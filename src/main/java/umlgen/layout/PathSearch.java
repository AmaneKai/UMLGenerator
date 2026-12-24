package umlgen.layout;

import java.util.*;

/** Finds the best path between two boxes with an A* search over cells and headings. */
class PathSearch {
    /** A line may be this many times longer than the gap between its boxes. */
    static final double MOST_DETOUR = 2;
    /** Added to that, since boxes close together may still need to go around something. */
    static final int EXTRA_LENGTH = 300;

    private static final int STEP_COST = 1;
    private static final int BEND_COST = 4;
    /** A line goes this many steps further to avoid crossing another one. */
    private static final int CROSSING_COST = 60;
    private static final int MOST_CROSSINGS = 8;

    private static final int UNREACHED = Integer.MAX_VALUE;
    private static final int NONE = -1;
    private static final Heading[] HEADINGS = Heading.values();

    private final RoutingGrid grid;
    // Kept for all searches, since clearing them each time is slow. An entry only counts if it was
    // set in the current round.
    private int[] costs;
    private int[] previous;
    private int[] rounds;
    private int round = 0;
    private final StepQueue open = new StepQueue();
    private final ReachabilityCheck reachability;

    PathSearch(RoutingGrid grid) {
        this.grid = grid;
        this.reachability = new ReachabilityCheck(grid);
    }

    /** Returns no points if there is no path. */
    List<Point> find(List<Port> from, List<Port> to, double gap, Rect target) {
        if (from.isEmpty() || to.isEmpty())
            return List.of();

        if (!reachability.areConnected(from, to))
            return List.of();

        return new Search(from, to, target, highestCost(gap), false).run();
    }

    /** The same, but the path may cross other lines where there is no good way around them. */
    List<Point> findAcross(List<Port> from, List<Port> to, double gap, Rect target) {
        if (from.isEmpty() || to.isEmpty())
            return List.of();

        double highestCost = highestCost(gap) + MOST_CROSSINGS * CROSSING_COST;
        return new Search(from, to, target, highestCost, true).run();
    }

    private double highestCost(double gap) {
        return (MOST_DETOUR * gap + EXTRA_LENGTH) / RoutingGrid.SPACING - 2 * Port.STUB;
    }

    /** The data of one search. A state is a cell together with the heading a line has there. */
    private class Search {
        private final Map<Integer, Port> starts = new HashMap<>();
        private final Map<Integer, Port> goals = new HashMap<>();
        /** A quick check that spares most cells the slower lookup in the goals. */
        private final BitSet goalCells = new BitSet();
        private final Rect target;
        private final double highestCost;
        private final boolean mayCross;

        Search(List<Port> from, List<Port> to, Rect target, double highestCost,
               boolean mayCross) {
            this.target = target;
            this.highestCost = highestCost;
            this.mayCross = mayCross;
            startRound();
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
                int state = open.firstState();
                boolean isOutdated = open.firstCost() > costOf(state);
                open.removeFirst();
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
            if (heading == current.opposite())
                return;
            // Two lines that bend at the same place would look like they swap.
            if (bends && grid.hasLine(cell))
                return;

            int column = grid.column(cell) + heading.getDx();
            int row = grid.row(cell) + heading.getDy();
            if (!grid.isOnPage(column, row))
                return;

            int next = grid.cell(column, row);
            boolean crosses = grid.hasLine(next);
            if (grid.isNearBox(next))
                return;
            if (crosses && !(mayCross && grid.isCrossable(next, heading)))
                return;

            int cost = costs[state] + STEP_COST + (bends ? BEND_COST : 0)
                    + (crosses ? CROSSING_COST : 0);
            if (cost + leastCostFrom(next) > highestCost)
                return;

            int nextState = state(next, heading);
            if (cost < costOf(nextState))
                reach(nextState, state, cost);
        }

        private void reach(int state, int from, int cost) {
            costs[state] = cost;
            rounds[state] = round;
            previous[state] = from;
            open.add(cost + leastCostFrom(cell(state)), state, cost);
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

    private void startRound() {
        if (costs == null) {
            costs = new int[Math.multiplyExact(grid.cellCount(), HEADINGS.length)];
            previous = new int[costs.length];
            rounds = new int[costs.length];
        }
        open.clear();
        round++;
    }

    private int costOf(int state) {
        return rounds[state] == round ? costs[state] : UNREACHED;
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
