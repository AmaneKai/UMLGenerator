package umlgen.layout;

/**
 * A place on the edge of a box where a line can attach.
 *
 * @param out the way that points away from the box
 */
record Port(int column, int row, Heading out) {
    /** Straight grid steps at both ends of a line, for an arrowhead or diamond. */
    static final int STUB = 2;
    /** Space to each side of the line for an arrowhead or diamond. */
    static final double HEAD_HALF = 7;
    /** Keeps the space for an arrowhead from touching the box and the end of the stub. */
    private static final int HEAD_INSET = 1;

    /** The port of a line that ends at the edge of a box. */
    static Port of(Point edge, Point outside) {
        return new Port(RoutingGrid.toCell(edge.x()), RoutingGrid.toCell(edge.y()),
                heading(edge, outside));
    }

    private static Heading heading(Point from, Point to) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        if (Math.abs(dx) >= Math.abs(dy))
            return dx >= 0 ? Heading.RIGHT : Heading.LEFT;

        return dy >= 0 ? Heading.DOWN : Heading.UP;
    }

    int stubColumn() {
        return column + out.getDx() * STUB;
    }

    int stubRow() {
        return row + out.getDy() * STUB;
    }

    Point edge() {
        return RoutingGrid.toPoint(column, row);
    }

    /** The space for an arrowhead or diamond, just outside the box. */
    Rect headSpace() {
        return headSpace(edge(), out);
    }

    /** The space for an arrowhead or diamond at exact (possibly non-grid) coordinates. */
    static Rect headSpace(Point edge, Point outside) {
        return headSpace(edge, heading(edge, outside));
    }

    private static Rect headSpace(Point edge, Heading out) {
        int length = STUB * RoutingGrid.SPACING - 2 * HEAD_INSET;
        double middle = HEAD_INSET + length / 2.0;
        Size size = out.isHorizontal() ? new Size(length, 2 * HEAD_HALF)
                : new Size(2 * HEAD_HALF, length);
        return Rect.centeredAt(edge.x() + out.getDx() * middle,
                edge.y() + out.getDy() * middle, size);
    }
}
