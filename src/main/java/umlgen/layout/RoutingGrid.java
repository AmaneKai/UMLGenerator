package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/**
 * The grid lines run on, and what is already in the way. Grid points are numbered row by row, and
 * such a number is called a cell.
 */
class RoutingGrid {
    /** Distance between grid lines. The edges of every box must lie on the grid. */
    static final int SPACING = 10;
    /** Grid steps next to a box that other lines stay out of. Has to be less than a port's stub. */
    private static final int CLEARANCE = 1;

    private final int columns;
    private final int rows;
    private final List<Rect> boxes;
    /** Cells inside a box or too close to one. Only the ends of a line may use those. */
    private final boolean[] nearBox;
    private final boolean[] horizontal;
    private final boolean[] vertical;
    /** Cells that arrowheads and texts keep even from lines that may cross others. */
    private final boolean[] uncrossable;
    /** Arrowheads and text. */
    private final List<Rect> reserved = new ArrayList<>();

    RoutingGrid(double width, double height, List<Rect> boxes) {
        this.columns = toCell(roundUp(width)) + 1;
        this.rows = toCell(roundUp(height)) + 1;
        this.boxes = List.copyOf(boxes);
        // Fails for a page too large to number, instead of silently wrapping around.
        int cells = Math.multiplyExact(columns, rows);
        nearBox = new boolean[cells];
        horizontal = new boolean[cells];
        vertical = new boolean[cells];
        uncrossable = new boolean[cells];
        this.boxes.forEach(this::markNear);
    }

    private void markNear(Rect box) {
        int firstRow = Math.max(0, toCell(box.y()) - CLEARANCE);
        int lastRow = Math.min(rows - 1, toCell(box.bottom()) + CLEARANCE);
        int firstColumn = Math.max(0, toCell(box.x()) - CLEARANCE);
        int lastColumn = Math.min(columns - 1, toCell(box.right()) + CLEARANCE);

        for (int row = firstRow; row <= lastRow; row++) {
            Arrays.fill(nearBox, cell(firstColumn, row), cell(lastColumn, row) + 1, true);
        }
    }

    static double roundUp(double length) {
        return Math.ceil(length / SPACING) * SPACING;
    }

    /** The column or row at a coordinate. */
    static int toCell(double coordinate) {
        return Math.toIntExact(Math.round(coordinate / SPACING));
    }

    static Point toPoint(int column, int row) {
        return new Point(column * SPACING, row * SPACING);
    }

    int cellCount() {
        return nearBox.length;
    }

    int cell(int column, int row) {
        return row * columns + column;
    }

    int column(int cell) {
        return cell % columns;
    }

    int row(int cell) {
        return cell / columns;
    }

    /** Whether lines may run here, which leaves out the edge of the page. */
    boolean isOnPage(int column, int row) {
        return column >= 1 && row >= 1 && column < columns - 1 && row < rows - 1;
    }

    boolean isNearBox(int cell) {
        return nearBox[cell];
    }

    boolean hasLine(int cell) {
        return horizontal[cell] || vertical[cell];
    }

    /** Whether there is only one straight line here, which runs the other way. */
    boolean isCrossable(int cell, Heading heading) {
        boolean hasOther = heading.isHorizontal() ? vertical[cell] : horizontal[cell];
        boolean hasSame = heading.isHorizontal() ? horizontal[cell] : vertical[cell];
        return hasOther && !hasSame && !uncrossable[cell];
    }

    /** Whether there are no boxes, lines, arrowheads or texts here. */
    boolean isClear(Rect rect) {
        return isFreeOfBoxes(rect) && isUnused(rect);
    }

    /** Whether this is on the page and outside of all boxes, which never changes. */
    boolean isFreeOfBoxes(Rect rect) {
        return rect.x() >= SPACING && rect.y() >= SPACING
                && rect.right() <= (columns - 2) * SPACING && rect.bottom() <= (rows - 2) * SPACING
                && !overlapsAny(rect, boxes);
    }

    /** Whether there are no lines, arrowheads or texts here. Only for places on the page. */
    boolean isUnused(Rect rect) {
        return !isUsed(horizontal, cellBefore(rect.x()), cellAfter(rect.right()),
                        cellAfter(rect.y()), cellBefore(rect.bottom()))
                && !isUsed(vertical, cellAfter(rect.x()), cellBefore(rect.right()),
                        cellBefore(rect.y()), cellAfter(rect.bottom()))
                && !overlapsAny(rect, reserved);
    }

    // Plain loops instead of streams, since these run many millions of times.
    private boolean isUsed(boolean[] lines, int firstColumn, int lastColumn, int firstRow,
                           int lastRow) {
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (lines[cell(column, row)])
                    return true;
            }
        }
        return false;
    }

    private static boolean overlapsAny(Rect rect, List<Rect> others) {
        for (int i = 0; i < others.size(); i++) {
            if (rect.overlaps(others.get(i)))
                return true;
        }
        return false;
    }

    /** Keeps later lines out of an arrowhead or text. */
    void reserve(Rect rect) {
        reserved.add(rect);
        cellsOnRows(rect).forEach(cell -> horizontal[cell] = uncrossable[cell] = true);
        cellsOnColumns(rect).forEach(cell -> vertical[cell] = uncrossable[cell] = true);
    }

    void reserve(Segment segment) {
        boolean[] used = segment.isHorizontal() ? horizontal : vertical;
        cells(toCell(segment.left()), toCell(segment.right()),
                toCell(segment.top()), toCell(segment.bottom())).forEach(cell -> used[cell] = true);
    }

    /** Cells where a horizontal line would touch the rectangle, up to one step past its sides. */
    private IntStream cellsOnRows(Rect rect) {
        return cells(cellBefore(rect.x()), cellAfter(rect.right()),
                cellAfter(rect.y()), cellBefore(rect.bottom()));
    }

    /** Cells where a vertical line would touch the rectangle, up to one step past its ends. */
    private IntStream cellsOnColumns(Rect rect) {
        return cells(cellAfter(rect.x()), cellBefore(rect.right()),
                cellBefore(rect.y()), cellAfter(rect.bottom()));
    }

    private static int cellBefore(double coordinate) {
        return (int) Math.floor(coordinate / SPACING);
    }

    private static int cellAfter(double coordinate) {
        return (int) Math.ceil(coordinate / SPACING);
    }

    private IntStream cells(int firstColumn, int lastColumn, int firstRow, int lastRow) {
        return IntStream.rangeClosed(firstRow, lastRow)
                .flatMap(row -> IntStream.rangeClosed(firstColumn, lastColumn)
                        .map(column -> cell(column, row)));
    }
}
