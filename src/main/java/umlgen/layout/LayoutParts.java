package umlgen.layout;

import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/**
 * Sorts everything in a layout into parts that can only move sideways together, such as a box and
 * the upright lines that start at its bottom. Level lines belong to no part, since they stretch.
 */
class LayoutParts {
    private static final double TOLERANCE = 0.001;

    enum Kind { BOX, LINE, SMALL }

    /** Something that keeps its size, and the number of the part it moves with. */
    record Item(Rect rect, Kind kind, int part) {}

    /** The numbers of the parts that the pieces of a route belong to. The label may have none. */
    private record RouteParts(int[] points, int label) {}

    /** A level piece of a line, which ends at two parts. */
    record Link(int left, int right, double length) {}

    private final Layout layout;
    /** For each number, another one of the same part, or itself. */
    private final int[] parents;
    private final List<RouteParts> routeParts = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();

    LayoutParts(Layout layout, LayoutInput content) {
        this.layout = layout;
        // One for each box, each point and each label. Those that move together are then joined.
        int count = layout.boxes().size() + layout.routes().stream()
                .mapToInt(route -> route.points().size() + 1).sum();
        parents = IntStream.range(0, count).toArray();

        Map<String, Integer> boxes = new HashMap<>();
        for (Box box : content.boxes()) boxes.put(box.id(), boxes.size());
        int next = boxes.size();
        for (int number = 0; number < layout.routes().size(); number++) {
            Line line = content.lines().get(number);
            next = addRoute(layout.routes().get(number), boxes.get(line.from()),
                    boxes.get(line.to()), next);
        }
        for (int number = 0; number < layout.routes().size(); number++)
            joinTrunk(number);
        addItems();
    }

    private int addRoute(Route route, int from, int to, int first) {
        List<Point> points = route.points();
        int[] numbers = IntStream.range(first, first + points.size()).toArray();
        for (int i = 1; i < numbers.length; i++) {
            if (isUpright(points.get(i - 1), points.get(i)))
                join(numbers[i - 1], numbers[i]);
        }
        join(numbers[0], from);
        if (!route.joins())
            join(numbers[numbers.length - 1], to);

        int label = first + points.size();
        uprightPieces(route).filter(piece -> isOn(route.label(), points, piece)).findFirst()
                .ifPresent(piece -> join(label, numbers[piece]));
        routeParts.add(new RouteParts(numbers, label));
        return label + 1;
    }

    /** The numbers of the points where upright pieces end. */
    private static Stream<Integer> uprightPieces(Route route) {
        List<Point> points = route.points();
        return IntStream.range(1, points.size())
                .filter(i -> isUpright(points.get(i - 1), points.get(i))).boxed();
    }

    private static boolean isUpright(Point start, Point end) {
        return Math.abs(start.x() - end.x()) < TOLERANCE;
    }

    private static boolean isOn(Rect label, List<Point> points, int piece) {
        if (label == null)
            return false;

        Point middle = new Point(label.x() + label.width() / 2, label.y() + label.height() / 2);
        return Math.abs(points.get(piece).x() - middle.x()) <= label.width() / 2
                && isBetween(middle.y(), points.get(piece - 1).y(), points.get(piece).y());
    }

    private static boolean isBetween(double value, double end, double otherEnd) {
        return value >= Math.min(end, otherEnd) && value <= Math.max(end, otherEnd);
    }

    /** A line that ends on the side of an upright one moves with it. */
    private void joinTrunk(int number) {
        Route route = layout.routes().get(number);
        if (!route.joins())
            return;

        Point end = route.points().get(route.points().size() - 1);
        int endNumber = lastOf(routeParts.get(number).points());
        for (int other = 0; other < layout.routes().size(); other++) {
            if (other == number) continue;
            List<Point> points = layout.routes().get(other).points();
            int[] numbers = routeParts.get(other).points();
            uprightPieces(layout.routes().get(other))
                    .filter(piece -> isUpright(points.get(piece), end)
                            && isBetween(end.y(), points.get(piece - 1).y(), points.get(piece).y()))
                    .forEach(piece -> join(endNumber, numbers[piece]));
        }
    }

    private void addItems() {
        for (int box = 0; box < layout.boxes().size(); box++)
            items.add(new Item(layout.boxes().get(box), Kind.BOX, find(box)));
        for (int number = 0; number < layout.routes().size(); number++)
            addItems(layout.routes().get(number), routeParts.get(number));
    }

    private void addItems(Route route, RouteParts parts) {
        List<Point> points = route.points();
        uprightPieces(route).forEach(piece -> {
            Point start = points.get(piece - 1);
            Point end = points.get(piece);
            Rect rect = new Rect(start.x(), Math.min(start.y(), end.y()), 0,
                    Math.abs(start.y() - end.y()));
            items.add(new Item(rect, Kind.LINE, find(parts.points()[piece])));
        });

        int last = points.size() - 1;
        int endPart = find(parts.points()[last]);
        addSmall(Port.of(points.get(0), points.get(1)).headSpace(), find(parts.points()[0]));
        if (!route.joins())
            addSmall(Port.of(points.get(last), points.get(last - 1)).headSpace(), endPart);
        addSmall(route.end(), endPart);
        addSmall(route.label(), find(parts.label()));
    }

    private void addSmall(Rect rect, int part) {
        if (rect != null)
            items.add(new Item(rect, Kind.SMALL, part));
    }

    private static int lastOf(int[] numbers) {
        return numbers[numbers.length - 1];
    }

    private int find(int number) {
        int part = number;
        while (parents[part] != part)
            part = parents[part];
        return part;
    }

    private void join(int number, int other) {
        parents[find(number)] = find(other);
    }

    /** Part numbers are below this. */
    int numberCount() {
        return parents.length;
    }

    List<Item> items() {
        return Collections.unmodifiableList(items);
    }

    List<Link> links() {
        List<Link> links = new ArrayList<>();
        for (int number = 0; number < routeParts.size(); number++) {
            List<Point> points = layout.routes().get(number).points();
            int[] numbers = routeParts.get(number).points();
            for (int i = 1; i < numbers.length; i++) {
                int start = find(numbers[i - 1]);
                int end = find(numbers[i]);
                if (start != end)
                    links.add(new Link(start, end, points.get(i).x() - points.get(i - 1).x()));
            }
        }
        return links;
    }

    Layout layout() {
        return layout;
    }

    /** @param moves how far to the right each part goes */
    Layout moved(double[] moves, double width) {
        List<Rect> boxes = IntStream.range(0, layout.boxes().size())
                .mapToObj(box -> moved(layout.boxes().get(box), moves[find(box)])).toList();
        List<Route> routes = IntStream.range(0, layout.routes().size())
                .mapToObj(number -> moved(layout.routes().get(number), routeParts.get(number),
                        piece -> moves[find(piece)])).toList();
        return new Layout(width, layout.height(), boxes, routes);
    }

    private static Route moved(Route route, RouteParts parts, IntToDoubleFunction moves) {
        List<Point> points = IntStream.range(0, route.points().size()).mapToObj(i -> {
            Point point = route.points().get(i);
            return new Point(point.x() + moves.applyAsDouble(parts.points()[i]), point.y());
        }).toList();
        return new Route(points, moved(route.label(), moves.applyAsDouble(parts.label())),
                moved(route.end(), moves.applyAsDouble(lastOf(parts.points()))), route.joins());
    }

    private static Rect moved(Rect rect, double way) {
        return rect == null ? null : rect.movedBy(new Point(way, 0));
    }
}
