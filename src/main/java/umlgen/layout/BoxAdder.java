package umlgen.layout;

import java.util.*;

import lombok.*;

/** Adds small boxes to a drawing, each with a line to a box that is already there. */
@RequiredArgsConstructor
public class BoxAdder {
    /** Boxes further apart than this get a new one between them instead of a line. */
    private static final int NEAR = 400;
    private static final int FARTHEST = 900;
    private static final int STEP = 2 * RoutingGrid.SPACING;
    /** Free space around a new box, enough for arrowheads and for lines to pass. */
    private static final int ROOM = 3 * RoutingGrid.SPACING;

    private final LineDrawing drawing;

    /** Draws the line if its boxes are close together and nothing is in the way. */
    public boolean addIfNear(Line line) {
        double gap = drawing.box(line.from()).gapTo(drawing.box(line.to()));
        return gap <= NEAR && drawing.draw(line, false);
    }

    /**
     * Places the box close to the other end of the line, and draws the line.
     *
     * @param line starts or ends at the new box
     * @return whether there was a place
     */
    public boolean add(Line line, Box box) {
        String other = line.from().equals(box.id()) ? line.to() : line.from();
        List<Rect> places = placesAround(drawing.box(other), box.size());
        // Only crosses others if there is no place at all where that is not needed.
        return add(line, box, places, false) || add(line, box, places, true);
    }

    private boolean add(Line line, Box box, List<Rect> places, boolean mayCross) {
        return places.stream().filter(place -> drawing.isClear(place.grownBy(ROOM)))
                .anyMatch(place -> drawing.drawWithBox(line, box.id(), place, mayCross));
    }

    /** The nearest ones first. */
    private static List<Rect> placesAround(Rect box, Size size) {
        double minimum = 2 * RoutingGrid.SPACING;
        double width = Math.max(minimum, RoutingGrid.roundUp(size.width()));
        double height = Math.max(minimum, RoutingGrid.roundUp(size.height()));
        List<Rect> places = new ArrayList<>();
        for (double x = box.x() - width - FARTHEST; x <= box.right() + FARTHEST; x += STEP) {
            for (double y = box.y() - height - FARTHEST; y <= box.bottom() + FARTHEST; y += STEP)
                places.add(new Rect(x, y, width, height));
        }
        places.removeIf(place -> place.gapTo(box) > FARTHEST);
        places.sort(Comparator.comparingDouble(box::gapTo));
        return places;
    }
}
