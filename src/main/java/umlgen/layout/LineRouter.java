package umlgen.layout;

import java.util.*;
import java.util.stream.*;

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
    /** The lines drawn so far that others may join. */
    private final Map<String, List<Route>> trunks = new HashMap<>();

    LineRouter(RoutingGrid grid) {
        this.grid = grid;
        this.search = new PathSearch(grid);
        this.texts = new TextPlacer(grid);
    }

    void addBox(Rect box) {
        grid.addBox(box);
        // The new box may take the space of arrowheads at the boxes around it.
        usablePorts.clear();
    }

    /**
     * Returns null if the line does not fit.
     *
     * @param mayCross whether it may cross other lines where there is no good way around them
     */
    Route find(Rect from, Rect to, Line line, boolean mayCross) {
        Set<Port> unusable = new HashSet<>();
        BitSet trunk = line.isLoop() || line.trunk() == null ? new BitSet() : trunk(line);
        for (int attempt = 0; attempt < MOST_ATTEMPTS; attempt++) {
            List<Point> points = line.isLoop() ? loop(from, unusable)
                    : path(from, to, trunk, unusable, mayCross);
            if (points.isEmpty())
                return null;

            if (!trunk.isEmpty() && isOnTrunk(trunk, points)) {
                Rect label = line.label() == null ? null
                        : texts.placeOnMiddle(points, line.label(), null);
                return new Route(points, label, null, true);
            }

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
    void reserve(Line line, Route route) {
        if (line.trunk() != null)
            trunks.computeIfAbsent(line.trunk(), key -> new ArrayList<>()).add(route);
        spaces(route).forEach(grid::reserve);
        route.segments().forEach(grid::reserve);
    }

    /** Lets later lines use the space of this one again. */
    void release(Line line, Route route) {
        if (line.trunk() != null)
            trunks.get(line.trunk()).remove(route);
        spaces(route).forEach(grid::release);
        route.segments().forEach(grid::release);
        usablePorts.clear();
    }

    /** What a route needs besides the line itself. */
    private static List<Rect> spaces(Route route) {
        Port start = Port.of(route.points().get(0), route.points().get(1));
        if (route.joins())
            return Stream.concat(Stream.of(start.headSpace()), route.texts()).toList();

        return Stream.concat(Stream.of(start.headSpace(), endPort(route.points()).headSpace()),
                route.texts()).toList();
    }

    private List<Point> path(Rect from, Rect to, BitSet trunk, Set<Port> unusable,
                             boolean mayCross) {
        List<Port> endPorts = new ArrayList<>(crossablePorts(to, mayCross));
        endPorts.removeAll(unusable);
        return search.find(crossablePorts(from, mayCross), endPorts, trunk,
                from.gapTo(to), to, mayCross);
    }

    /** A line that may cross others can do so right next to a box. */
    private List<Port> crossablePorts(Rect box, boolean mayCross) {
        List<Port> free = ports(box);
        if (!mayCross || !free.isEmpty())
            return free;

        return portsWithSpace(box).stream().filter(port -> grid.isUnused(port.headSpace())
                && grid.isCrossable(stubEnd(port), port.out())).toList();
    }

    /** The cells of all lines that this one may join. */
    private BitSet trunk(Line line) {
        BitSet cells = new BitSet();
        trunks.getOrDefault(line.trunk(), List.of()).stream()
                .flatMap(route -> route.segments().stream())
                .flatMapToInt(grid::cellsOf).forEach(cells::set);
        return cells;
    }

    private boolean isOnTrunk(BitSet trunk, List<Point> points) {
        Point end = points.get(points.size() - 1);
        return trunk.get(grid.cell(RoutingGrid.toCell(end.x()),
                RoutingGrid.toCell(end.y())));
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
     * The places on the edge of a box with enough free space for an arrowhead. What is unusable
     * once stays so until a line is released.
     */
    private List<Port> ports(Rect box) {
        if (!grid.hasBox(box)) {
            List<Port> ports = portsWithSpace(box);
            ports.removeIf(port -> !isUsable(port));
            return ports;
        }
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
