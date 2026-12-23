package umlgen.layout;

import java.util.*;

/**
 * A finished layout. Boxes and routes are in the same order as the input. Boxes may be larger than
 * asked, to fit their lines.
 */
public record Layout(double width, double height, List<Rect> boxes, List<Route> routes) {
    public double area() {
        return width * height;
    }

    int crossings() {
        List<List<Segment>> lines = routes.stream().map(Route::segments).toList();
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            for (int j = 0; j < lines.size(); j++) {
                if (i != j) count += crossings(lines.get(i), lines.get(j));
            }
        }

        return count;
    }

    private static int crossings(List<Segment> line, List<Segment> other) {
        int count = 0;
        for (Segment horizontal : line) {
            for (Segment vertical : other) {
                if (horizontal.crosses(vertical)) count++;
            }
        }

        return count;
    }

    /** Whether any line runs through a box, or through text other than its own label. */
    boolean hasLineThroughBoxOrText() {
        List<Rect> obstacles = new ArrayList<>(boxes);
        routes.stream().flatMap(Route::texts).forEach(obstacles::add);
        return routes.stream().anyMatch(route -> runsThroughAny(route, obstacles));
    }

    private static boolean runsThroughAny(Route route, List<Rect> obstacles) {
        for (Segment segment : route.segments()) {
            for (Rect obstacle : obstacles) {
                // Compared by identity, since another text may have the same place and size.
                if (obstacle != route.label() && segment.runsThrough(obstacle))
                    return true;
            }
        }

        return false;
    }
}
