package umlgen.layout;

/** One straight part of a line, either horizontal or vertical. */
record Segment(Point start, Point end) {
    /** Smaller differences come from rounding. */
    private static final double TOLERANCE = 0.01;
    /** Keeps the space around a segment off the box it starts from. */
    private static final double END_INSET = 0.5;

    boolean isHorizontal() {
        return Math.abs(start.y() - end.y()) < TOLERANCE;
    }

    boolean isVertical() {
        return Math.abs(start.x() - end.x()) < TOLERANCE;
    }

    double length() {
        return Math.abs(start.x() - end.x()) + Math.abs(start.y() - end.y());
    }

    double left() {
        return Math.min(start.x(), end.x());
    }

    double right() {
        return Math.max(start.x(), end.x());
    }

    double top() {
        return Math.min(start.y(), end.y());
    }

    double bottom() {
        return Math.max(start.y(), end.y());
    }

    /** Whether this horizontal segment crosses a vertical one. */
    boolean crosses(Segment vertical) {
        double x = vertical.start.x();
        double y = start.y();
        return isHorizontal() && vertical.isVertical()
                && x > left() && x < right() && y > vertical.top() && y < vertical.bottom();
    }

    boolean runsThrough(Rect rect) {
        return right() > rect.x() + TOLERANCE && left() < rect.right() - TOLERANCE
                && bottom() > rect.y() + TOLERANCE && top() < rect.bottom() - TOLERANCE;
    }

    /** The space this far to both sides of the segment. */
    Rect surroundings(double margin) {
        double inset = margin + END_INSET;
        double innerLength = length() - 2 * inset;
        return isHorizontal()
                ? new Rect(left() + inset, top() - margin, innerLength, 2 * margin)
                : new Rect(left() - margin, top() + inset, 2 * margin, innerLength);
    }
}
