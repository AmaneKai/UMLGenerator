package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

/** Puts parts of a diagram that have no lines between them next to each other, in rows. */
@UtilityClass
public class PagePacker {
    /** Boxes without any lines, in the given order. */
    public static Layout packBoxes(List<Size> sizes, double leastWidth) {
        if (sizes.isEmpty())
            return new Layout(0, 0, List.of(), List.of());

        int margin = Layout.PAGE_MARGIN;
        // With space on two sides only, so that it is not doubled between them.
        Layout packed = pack(sizes.stream().map(size -> {
            double width = RoutingGrid.roundUp(size.width());
            double height = RoutingGrid.roundUp(size.height());
            return new Layout(margin + width, margin + height,
                    List.of(new Rect(margin, margin, width, height)), List.of());
        }).toList(), Math.max(0, leastWidth - margin));
        return new Layout(packed.width() + margin, packed.height() + margin, packed.boxes(),
                packed.routes());
    }

    /**
     * Keeps the order of all boxes and routes, one part after the other.
     *
     * @param leastWidth how wide a row may be at least, even if the page could be narrower
     */
    public static Layout pack(List<Layout> parts, double leastWidth) {
        double widest = parts.stream().mapToDouble(Layout::width).max().orElse(0);
        double narrowest = Math.max(widest, leastWidth);
        List<Integer> order = highestFirst(parts);
        // The other widths worth trying are those where the first row is exactly full.
        List<Double> rowWidths = new ArrayList<>(List.of(narrowest));
        double firstRow = 0;
        for (int number : order) {
            firstRow += parts.get(number).width();
            if (firstRow > narrowest) rowWidths.add(firstRow);
        }
        double bestWidth = rowWidths.stream()
                .min(Comparator.comparingDouble(width ->
                        squaredDiagonal(rowSize(parts, order, width))))
                .orElseThrow();
        return inRows(parts, order, bestWidth);
    }

    /** Lowest for a page that is small and also not much longer than wide, or the reverse. */
    private static double squaredDiagonal(Size page) {
        return page.width() * page.width() + page.height() * page.height();
    }

    private static Size rowSize(List<Layout> parts, List<Integer> order, double rowWidth) {
        double x = 0;
        double y = 0;
        double rowHeight = 0;
        double width = 0;
        for (int number : order) {
            Layout part = parts.get(number);
            if (x + part.width() > rowWidth) {
                x = 0;
                y += rowHeight;
                rowHeight = 0;
            }
            x += part.width();
            width = Math.max(width, x);
            rowHeight = Math.max(rowHeight, part.height());
        }
        return new Size(width, y + rowHeight);
    }

    private static Layout inRows(List<Layout> parts, List<Integer> order, double rowWidth) {
        Point[] corners = new Point[parts.size()];
        double x = 0;
        double y = 0;
        double rowHeight = 0;
        double width = 0;
        for (int number : order) {
            Layout part = parts.get(number);
            if (x + part.width() > rowWidth) {
                x = 0;
                y += rowHeight;
                rowHeight = 0;
            }
            corners[number] = new Point(x, y);
            x += part.width();
            width = Math.max(width, x);
            rowHeight = Math.max(rowHeight, part.height());
        }
        return combined(parts, corners, new Size(width, y + rowHeight));
    }

    /** Leaves the least empty space below the others in a row. */
    private static List<Integer> highestFirst(List<Layout> parts) {
        return IntStream.range(0, parts.size()).boxed()
                .sorted(Comparator.comparingDouble(number -> -parts.get(number).height()))
                .toList();
    }

    private static Layout combined(List<Layout> parts, Point[] corners, Size page) {
        List<Rect> boxes = new ArrayList<>();
        List<Route> routes = new ArrayList<>();
        for (int i = 0; i < corners.length; i++) {
            Point corner = corners[i];
            parts.get(i).boxes().forEach(box -> boxes.add(box.movedBy(corner)));
            parts.get(i).routes().forEach(route -> routes.add(route.movedBy(corner)));
        }
        return new Layout(page.width(), page.height(), boxes, routes);
    }
}
