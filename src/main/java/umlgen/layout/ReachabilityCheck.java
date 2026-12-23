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

    /** The cells reached from one end, and those among them that still have to be continued. */
    private record Side(BitSet reached, Deque<Integer> open) {
        Side() {
            this(new BitSet(), new ArrayDeque<>());
        }

        void reach(int cell) {
            if (reached.get(cell))
                return;

            reached.set(cell);
            open.add(cell);
        }
    }

    private ReachabilityCheck(RoutingGrid grid, List<Port> from, List<Port> to) {
        this.grid = grid;
        this.start = side(from);
        this.end = side(to);
    }

    static boolean areConnected(RoutingGrid grid, List<Port> from, List<Port> to) {
        return new ReachabilityCheck(grid, from, to).run();
    }

    private Side side(List<Port> ports) {
        Side side = new Side();
        ports.forEach(port -> side.reach(grid.cell(port.stubColumn(), port.stubRow())));
        return side;
    }

    private boolean run() {
        if (start.reached().intersects(end.reached()))
            return true;

        while (!start.open().isEmpty() && !end.open().isEmpty()) {
            if (meetsWhenContinued(start, end) || meetsWhenContinued(end, start))
                return true;
        }

        return false;
    }

    /** Reaches the cells around the next open one, and tells if the other side has been there. */
    private boolean meetsWhenContinued(Side side, Side other) {
        int cell = side.open().remove();
        for (Heading heading : HEADINGS) {
            int column = grid.column(cell) + heading.getDx();
            int row = grid.row(cell) + heading.getDy();
            if (!grid.isOnPage(column, row))
                continue;

            int next = grid.cell(column, row);
            if (other.reached().get(next))
                return true;

            if (!grid.isNearBox(next) && !grid.hasLine(next))
                side.reach(next);
        }

        return false;
    }
}
