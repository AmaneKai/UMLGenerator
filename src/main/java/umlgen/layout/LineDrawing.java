package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/** Boxes that stay in place, and the lines drawn between them so far. */
public class LineDrawing {
    private final double width;
    private final double height;
    /** Keeps the order in which boxes were added. */
    private final Map<String, Rect> boxes = new LinkedHashMap<>();
    private final RoutingGrid grid;
    private final LineRouter router;
    private final List<Line> lines = new ArrayList<>();
    private final List<Route> routes = new ArrayList<>();

    LineDrawing(double width, double height, Map<String, Rect> boxes) {
        this.width = width;
        this.height = height;
        this.boxes.putAll(boxes);
        this.grid = new RoutingGrid(width, height, List.copyOf(boxes.values()));
        this.router = new LineRouter(grid);
    }

    /** The lines in the same order as the routes of the layout. */
    public List<Line> lines() {
        return List.copyOf(lines);
    }

    public Layout layout() {
        return new Layout(width, height, List.copyOf(boxes.values()), List.copyOf(routes));
    }

    /**
     * Draws the line if there is a way for it.
     *
     * @param mayCross whether it may cross others where there is no good way around them
     */
    boolean draw(Line line, boolean mayCross) {
        Route route = router.find(box(line.from()), box(line.to()), line, mayCross);
        if (route != null)
            keep(line, route);
        return route != null;
    }

    private void keep(Line line, Route route) {
        router.reserve(line, route);
        lines.add(line);
        routes.add(route);
    }

    /** Draws a line and the new box at one of its ends, if both have room there. */
    boolean drawWithBox(Line line, String newBox, Rect place, boolean mayCross) {
        if (boxes.containsKey(newBox))
            throw new IllegalArgumentException("duplicate box id: " + newBox);
        // Tried without keeping anything, since most places cannot be reached.
        boolean startsThere = line.from().equals(newBox);
        Route route = startsThere ? router.find(place, box(line.to()), line, mayCross)
                : router.find(box(line.from()), place, line, mayCross);
        if (route == null || runsThrough(route, place, startsThere))
            return false;

        boxes.put(newBox, place);
        router.addBox(place);
        keep(line, route);
        return true;
    }

    /** The new box is not in the way yet while its line is searched. */
    private static boolean runsThrough(Route route, Rect box, boolean startsThere) {
        List<Segment> segments = route.segments();
        List<Segment> others = startsThere ? segments.subList(1, segments.size())
                : segments.subList(0, segments.size() - 1);
        Rect near = box.grownBy(RoutingGrid.SPACING);
        return route.texts().anyMatch(text -> text.overlaps(box))
                || others.stream().anyMatch(part -> touches(part, near));
    }

    private static boolean touches(Segment part, Rect near) {
        return part.right() >= near.x() && near.right() >= part.left()
                && part.bottom() >= near.y() && near.bottom() >= part.top();
    }

    boolean isClear(Rect rect) {
        return grid.isClear(rect);
    }

    Rect box(String id) {
        Rect box = boxes.get(id);
        if (box == null)
            throw new IllegalArgumentException("no box named " + id);

        return box;
    }

    int lineCount() {
        return lines.size();
    }

    Line line(int number) {
        return lines.get(number);
    }

    double gap(int number) {
        Line line = lines.get(number);
        return box(line.from()).gapTo(box(line.to()));
    }

    double length(int number) {
        return routes.get(number).length();
    }

    int crossings(int number) {
        Route route = routes.get(number);
        return routes.stream().filter(other -> other != route)
                .mapToInt(other -> route.crossingsWith(other).size()).sum();
    }

    int crossings() {
        return IntStream.range(0, lines.size()).map(this::crossings).sum() / 2;
    }

    void remove(int number) {
        router.release(lines.get(number), routes.get(number));
        lines.remove(number);
        routes.remove(number);
    }

    /**
     * Draws some lines again, in the given order. Keeps the old ones if that is not better.
     *
     * @return whether it was better
     */
    boolean redraw(List<Integer> numbers) {
        List<Route> before = numbers.stream().map(routes::get).toList();
        double oldCost = cost(numbers);
        numbers.forEach(number -> router.release(lines.get(number), routes.get(number)));

        List<Integer> found = new ArrayList<>();
        for (int number : numbers) {
            Line line = lines.get(number);
            Route route = router.find(box(line.from()), box(line.to()), line, true);
            if (route == null)
                break;

            router.reserve(line, route);
            routes.set(number, route);
            found.add(number);
        }
        if (found.size() == numbers.size() && cost(numbers) < oldCost)
            return true;

        found.forEach(number -> router.release(lines.get(number), routes.get(number)));
        for (int i = 0; i < numbers.size(); i++) {
            int number = numbers.get(i);
            routes.set(number, before.get(i));
            router.reserve(lines.get(number), before.get(i));
        }
        return false;
    }

    private double cost(List<Integer> numbers) {
        return numbers.stream().mapToDouble(this::cost).sum();
    }

    /** The length of a line, with each crossing as bad as the way it may take to avoid one. */
    double cost(int number) {
        double crossing = PathSearch.CROSSING_COST * RoutingGrid.SPACING;
        return crossing * crossings(number) + length(number);
    }
}
