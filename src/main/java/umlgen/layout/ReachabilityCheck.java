package umlgen.layout;

import java.util.*;

/**
 * Checks whether free cells lead from one box to another. Searches from both ends in turn, so it
 * ends quickly when either of them is walled in, where a path search would look at the whole page
 * first.
 */
class ReachabilityCheck {
    private static final Heading[] HEADINGS = Heading.values();

    private final RoutingGrid grid;
    private final Side start;
    private final Side end;
    private int round = 0;

    /** The cells reached from one end, and those among them that still have to be continued. */
    private class Side {
        /** Kept for all checks. A cell only counts as reached if it was in the current round. */
        private final int[] rounds;
        /** Every cell is added at most once, so this never gets too small. */
        private final int[] open;
        private int next = 0;
        private int count = 0;

        Side(int cellCount) {
            rounds = new int[cellCount];
            open = new int[cellCount];
        }

        void reach(int cell) {
            if (hasReached(cell))
                return;

            rounds[cell] = round;
            open[count++] = cell;
        }

        void restart(List<Port> ports, BitSet cells) {
            next = 0;
            count = 0;
            ports.forEach(port -> reach(grid.cell(port.stubColumn(), port.stubRow())));
            cells.stream().forEach(this::reach);
        }

        boolean hasReached(int cell) {
            return rounds[cell] == round;
        }

        boolean isDone() {
            return next == count;
        }

        boolean meets(Side other) {
            for (int i = 0; i < count; i++) {
                if (other.hasReached(open[i]))
                    return true;
            }
            return false;
        }
    }

    ReachabilityCheck(RoutingGrid grid) {
        this.grid = grid;
        this.start = new Side(grid.cellCount());
        this.end = new Side(grid.cellCount());
    }

    /** @param trunk cells of lines that count as part of the second box */
    boolean areConnected(List<Port> from, List<Port> to, BitSet trunk, boolean mayCross) {
        round++;
        start.restart(from, new BitSet());
        end.restart(to, trunk);
        return run(mayCross);
    }

    private boolean run(boolean mayCross) {
        if (start.meets(end))
            return true;

        while (!start.isDone() && !end.isDone()) {
            if (meetsWhenContinued(start, end, mayCross)
                    || meetsWhenContinued(end, start, mayCross))
                return true;
        }

        return false;
    }

    /** Reaches the cells around the next open one, and tells if the other side has been there. */
    private boolean meetsWhenContinued(Side side, Side other, boolean mayCross) {
        int cell = side.open[side.next++];
        for (Heading heading : HEADINGS) {
            int column = grid.column(cell) + heading.getDx();
            int row = grid.row(cell) + heading.getDy();
            if (!grid.isOnPage(column, row))
                continue;

            int next = grid.cell(column, row);
            if (other.hasReached(next))
                return true;

            if (!grid.isNearBox(next)
                    && (!grid.hasLine(next) || mayCross && grid.isCrossable(next, heading)))
                side.reach(next);
        }

        return false;
    }
}
