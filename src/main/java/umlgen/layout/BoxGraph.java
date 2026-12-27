package umlgen.layout;

import java.util.*;

/** Boxes and lines by number, with box sizes on the grid and large enough for the lines. */
class BoxGraph {
    /** Grid steps along the edge of a box for each line that ends there. */
    private static final int EDGE_SPACE = 3;

    private final List<Line> lines;
    private final double[] widths;
    private final double[] heights;
    private final int[] from;
    private final int[] to;

    /** @param later lines drawn afterwards, which need room on the edge of the box they start at */
    BoxGraph(LayoutInput input, List<Line> later) {
        lines = input.lines();
        int boxCount = input.boxes().size();
        widths = new double[boxCount];
        heights = new double[boxCount];

        Map<String, Integer> numbers = new HashMap<>();
        for (Box box : input.boxes()) numbers.put(box.id(), numbers.size());
        from = lines.stream().mapToInt(line -> numbers.get(line.from())).toArray();
        to = lines.stream().mapToInt(line -> numbers.get(line.to())).toArray();

        int[] lineEnds = countLineEnds(boxCount);
        for (Line line : later) {
            Integer box = numbers.get(line.from());
            if (box == null)
                throw new IllegalArgumentException("no box named " + line.from());
            lineEnds[box]++;
        }
        double minWithLines = 2 * RoutingGrid.SPACING;
        for (int box = 0; box < boxCount; box++) {
            Size size = input.boxes().get(box).size();
            double width = RoutingGrid.roundUp(size.width());
            double height = RoutingGrid.roundUp(size.height());
            if (lineEnds[box] > 0) {
                width = Math.max(width, minWithLines);
                height = Math.max(height, minWithLines);
            }
            widths[box] = width;
            double needed = (double) lineEnds[box] * EDGE_SPACE * RoutingGrid.SPACING;
            double missing = needed - 2 * (widths[box] + height);
            heights[box] = missing > 0 ? RoutingGrid.roundUp(height + missing / 2) : height;
        }
    }

    private int[] countLineEnds(int boxCount) {
        int[] lineEnds = new int[boxCount];
        Set<String> trunks = new HashSet<>();
        for (int line = 0; line < from.length; line++) {
            lineEnds[from[line]]++;
            // Lines of the same trunk share one end.
            String trunk = lines.get(line).trunk();
            if (trunk == null || trunks.add(trunk))
                lineEnds[to[line]]++;
        }
        return lineEnds;
    }

    int boxCount() {
        return widths.length;
    }

    int lineCount() {
        return from.length;
    }

    double width(int box) {
        return widths[box];
    }

    double height(int box) {
        return heights[box];
    }

    int from(int line) {
        return from[line];
    }

    int to(int line) {
        return to[line];
    }

    boolean isLoop(int line) {
        return from[line] == to[line];
    }

    /** Whether two lines meet at a box. */
    boolean shareBox(int line, int other) {
        return from[line] == from[other] || from[line] == to[other]
                || to[line] == from[other] || to[line] == to[other];
    }

    /** The box at the other end of a line, or -1 if the line does not touch the given box. */
    int otherEnd(int line, int box) {
        if (from[line] == box)
            return to[line];

        return to[line] == box ? from[line] : -1;
    }
}
