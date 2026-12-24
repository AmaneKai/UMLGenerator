package umlgen.layout;

import java.util.*;

/**
 * Finds a right-angled path for each line around boxes that are already in place. Lines do not
 * touch each other unless asked, and arrowheads and text get space of their own.
 */
class LineRouter {
    private static final int MOST_ATTEMPTS = 12;
    // Sizes of a loop, in grid steps.
    private static final int LOOP_STEP = 3;
    private static final int SMALLEST_LOOP_DEPTH = Port.STUB + 1;
    private static final int LARGEST_LOOP_DEPTH = Port.STUB + 12;
    private static final int LARGEST_LOOP_SPAN = 9;
    private static final double LOOP_MARGIN = 1;

    private final RoutingGrid grid;
    private final PathSearch search;
    private final TextPlacer texts;
    private final Map<Rect, List<Port>> usablePorts = new HashMap<>();

    LineRouter(RoutingGrid grid) {
        this.grid = grid;
        this.search = new PathSearch(grid);
        this.texts = new TextPlacer(grid);
    }

    /** Keeps the space for the line. Returns null if it does not fit. */
    Route route(Rect from, Rect to, Line line) {
        Route route = find(from, to, line, false);
        if (route != null)
            reserve(route);
        return route;
    }

    /**
     * Returns null if the line does not fit.
     *
     * @param mayCross whether it may cross other lines where there is no good way around them
     */
    Route find(Rect from, Rect to, Line line, boolean mayCross) {
        Set<Port> unusable = new HashSet<>();
        for (int attempt = 0; attempt < MOST_ATTEMPTS; attempt++) {
            List<Point> points = line.isLoop() ? loop(from, unusable)
                    : path(from, to, unusable, mayCross);
            if (points.isEmpty())
                return null;

            Port end = endPort(points);
            Rect endText = line.end() == null ? null : texts.placeAtEnd(points, end, line.end());
            if (line.end() != null && endText == null) {
                unusable.add(end);
                continue;
            }
            // A line too short for its label goes without: how it is drawn already says the same.
            Rect label = line.label() == null ? null
                    : texts.placeOnMiddle(points, line.label(), endText);
            return new Route(points, label, endText);
        }

        return null;
    }

    private static Port endPort(List<Point> points) {
        return Port.of(points.get(points.size() - 1), points.get(points.size() - 2));
    }

    /** Keeps later lines away from this one. */
    void reserve(Route route) {
        grid.reserve(Port.of(route.points().get(0), route.points().get(1)).headSpace());
        grid.reserve(endPort(route.points()).headSpace());
        route.texts().forEach(grid::reserve);
        route.segments().forEach(grid::reserve);
    }

    private List<Point> path(Rect from, Rect to, Set<Port> unusable,
                             boolean mayCross) {
        List<Port> endPorts = ports(to);
        endPorts.removeAll(unusable);
        return mayCross ? search.findAcross(ports(from), endPorts, from.gapTo(to), to)
                : search.find(ports(from), endPorts, from.gapTo(to), to);
    }

    /** A small loop on one side of a box, or nothing if there is no room. */
    private List<Point> loop(Rect box, Set<Port> unusable) {
        List<Port> ports = ports(box);
        for (int depth = SMALLEST_LOOP_DEPTH; depth <= LARGEST_LOOP_DEPTH; depth += LOOP_STEP) {
            for (Port start : ports) {
                List<Point> points = loop(start, depth, ports, unusable);
                if (!points.isEmpty())
                    return points;
            }
        }

        return List.of();
    }

    private List<Point> loop(Port start, int depth, List<Port> ports, Set<Port> unusable) {
        for (int span = LOOP_STEP; span <= LARGEST_LOOP_SPAN; span += LOOP_STEP) {
            Port end = start.out().isHorizontal()
                    ? new Port(start.column(), start.row() + span, start.out())
                    : new Port(start.column() + span, start.row(), start.out());
            if (!ports.contains(end) || unusable.contains(end))
                continue;

            List<Point> points = List.of(
                    start.edge(), away(start, depth), away(end, depth), end.edge());
            boolean isClear = Route.segments(points).stream()
                    .allMatch(segment -> grid.isClear(segment.surroundings(LOOP_MARGIN)));
            if (isClear)
                return points;
        }

        return List.of();
    }

    private static Point away(Port port, int steps) {
        return RoutingGrid.toPoint(port.column() + port.out().getDx() * steps,
                port.row() + port.out().getDy() * steps);
    }

    /**
     * The places on the edge of a box with enough free space for an arrowhead. Space is never
     * freed again, so what is unusable once does not have to be checked later.
     */
    private List<Port> ports(Rect box) {
        List<Port> usable = usablePorts.computeIfAbsent(box, this::portsWithSpace);
        usable.removeIf(port -> !isUsable(port));
        return new ArrayList<>(usable);
    }

    private List<Port> portsWithSpace(Rect box) {
        List<Port> ports = new ArrayList<>();
        int left = RoutingGrid.toCell(box.x());
        int right = RoutingGrid.toCell(box.right());
        int top = RoutingGrid.toCell(box.y());
        int bottom = RoutingGrid.toCell(box.bottom());
        for (int row = top + 1; row < bottom; row++) {
            ports.add(new Port(right, row, Heading.RIGHT));
            ports.add(new Port(left, row, Heading.LEFT));
        }

        for (int column = left + 1; column < right; column++) {
            ports.add(new Port(column, bottom, Heading.DOWN));
            ports.add(new Port(column, top, Heading.UP));
        }

        // The end of the stub is only on the page if the rest is.
        ports.removeIf(port -> !grid.isFreeOfBoxes(port.headSpace())
                || grid.isNearBox(stubEnd(port)));
        return ports;
    }

    private boolean isUsable(Port port) {
        // Another line may pass right at the end of the space for the arrowhead.
        return !grid.hasLine(stubEnd(port)) && grid.isUnused(port.headSpace());
    }

    private int stubEnd(Port port) {
        return grid.cell(port.stubColumn(), port.stubRow());
    }
}
