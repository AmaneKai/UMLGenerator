package umlgen.layout;

import java.util.*;

/** The centers of all boxes, by number. Owned by whoever created it, and only changed by them. */
record Centers(double[] x, double[] y) {
    static Centers of(Layout layout) {
        List<Rect> boxes = layout.boxes();
        return new Centers(
                boxes.stream().mapToDouble(box -> box.x() + box.width() / 2).toArray(),
                boxes.stream().mapToDouble(box -> box.y() + box.height() / 2).toArray());
    }

    Centers copy() {
        return new Centers(x.clone(), y.clone());
    }
}
