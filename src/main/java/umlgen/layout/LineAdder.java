package umlgen.layout;

import java.util.*;

/** Draws more lines into a finished layout, without moving anything in it. */
public class LineAdder {
    private final Layout layout;
    private final Map<String, Rect> boxes = new HashMap<>();
    private final LineRouter router;
    private final List<Route> routes;

    /** @param boxes in the same order as in the layout */
    public LineAdder(List<Box> boxes, Layout layout) {
        if (boxes.size() != layout.boxes().size())
            throw new IllegalArgumentException("the layout has other boxes");

        this.layout = layout;
        for (int i = 0; i < boxes.size(); i++)
            this.boxes.put(boxes.get(i).id(), layout.boxes().get(i));
        this.router = new LineRouter(
                new RoutingGrid(layout.width(), layout.height(), layout.boxes()));
        this.routes = new ArrayList<>(layout.routes());
        this.routes.forEach(router::reserve);
    }

    /** A way for the line that crosses no other, if there is one. */
    public Optional<Route> find(Line line) {
        return find(line, false);
    }

    /** A way for the line that crosses others only where there is no good way around them. */
    public Optional<Route> findAcross(Line line) {
        return find(line, true);
    }

    private Optional<Route> find(Line line, boolean mayCross) {
        return Optional.ofNullable(router.find(
                boxes.get(line.from()), boxes.get(line.to()), line, mayCross));
    }

    public int crossings(Route route) {
        return routes.stream().mapToInt(route::crossingsWith).sum();
    }

    /** Only for a route that was found after the last one was added. */
    public void add(Route route) {
        router.reserve(route);
        routes.add(route);
    }

    /** The lines that were added come last, in that order. */
    public Layout layout() {
        return new Layout(layout.width(), layout.height(), layout.boxes(), List.copyOf(routes));
    }
}
