package umlgen.layout;

public record Rect(double x, double y, double width, double height) {
    static Rect centeredAt(double centerX, double centerY, Size size) {
        return new Rect(centerX - size.width() / 2, centerY - size.height() / 2,
                size.width(), size.height());
    }

    Rect movedBy(Point way) {
        return new Rect(x + way.x(), y + way.y(), width, height);
    }

    /** With this much more on every side. */
    Rect grownBy(double space) {
        return new Rect(x - space, y - space, width + 2 * space, height + 2 * space);
    }

    double right() {
        return x + width;
    }

    double bottom() {
        return y + height;
    }

    boolean overlaps(Rect other) {
        return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
    }

    /** Horizontal plus vertical space between two boxes. */
    double gapTo(Rect other) {
        double horizontal = Math.max(x - other.right(), other.x - right());
        double vertical = Math.max(y - other.bottom(), other.y - bottom());
        return Math.max(0, horizontal) + Math.max(0, vertical);
    }

    /** Horizontal plus vertical distance between the centers. */
    double centerDistanceTo(Rect other) {
        return Math.abs(x + width / 2 - other.x - other.width / 2)
                + Math.abs(y + height / 2 - other.y - other.height / 2);
    }
}
