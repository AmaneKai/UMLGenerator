package umlgen.layout;

import java.util.*;

import lombok.*;

/** Finds free places for the texts of a line. */
@RequiredArgsConstructor
class TextPlacer {
    /** Space between a text at the end of a line and the box. */
    private static final int[] END_OFFSETS = {3, 13, 23};
    private static final int[] SIDES = {1, -1};
    private static final double SPACE_BESIDE_HEAD = Port.HEAD_HALF + 1;
    /** Line left visible between a label and a corner. */
    private static final double LABEL_MARGIN = 3;
    private static final double LABEL_STEP = RoutingGrid.SPACING / 2.0;
    private static final double LINE_MARGIN = 1;

    private final RoutingGrid grid;

    /** A label with its distance from the middle of the line. */
    private record Candidate(Rect text, double distance) {}

    /** Beside the end of the line, close to the box. Returns null if there is no room. */
    Rect placeAtEnd(List<Point> points, Port end, Size size) {
        List<Segment> segments = Route.segments(points);
        for (int offset : END_OFFSETS) {
            for (int side : SIDES) {
                Rect text = besideEnd(end, size, offset, side);
                if (grid.isClear(text) && !isTouchedBy(segments, text))
                    return text;
            }
        }

        return null;
    }

    private static Rect besideEnd(Port end, Size size, int offset, int side) {
        Heading out = end.out();
        double sideways = side * SPACE_BESIDE_HEAD;
        if (out.isHorizontal()) {
            return Rect.centeredAt(
                    end.edge().x() + out.getDx() * (offset + size.width() / 2),
                    end.edge().y() + sideways + side * size.height() / 2, size);
        }

        return Rect.centeredAt(
                end.edge().x() + sideways + side * size.width() / 2,
                end.edge().y() + out.getDy() * (offset + size.height() / 2), size);
    }

    /**
     * On a straight part of the line, as close to its middle as possible.
     * Returns null if there is no room.
     *
     * @param endText text the label has to stay clear of, or null
     */
    Rect placeOnMiddle(List<Point> points, Size size, Rect endText) {
        List<Segment> segments = Route.segments(points);
        double middle = segments.stream().mapToDouble(Segment::length).sum() / 2;
        Candidate best = new Candidate(null, Double.MAX_VALUE);
        double walked = 0;
        for (int i = 0; i < segments.size(); i++) {
            for (Candidate candidate : candidates(segments, i, size, middle - walked)) {
                if (candidate.distance() >= best.distance())
                    continue;
                if (isFree(candidate.text(), endText, otherParts(segments, i)))
                    best = candidate;
            }

            walked += segments.get(i).length();
        }

        return best.text();
    }

    /** @param middle where the middle of the line is, measured from the start of the segment */
    private static List<Candidate> candidates(List<Segment> segments, int index, Size size,
                                              double middle) {
        Segment segment = segments.get(index);
        double half = (segment.isHorizontal() ? size.width() : size.height()) / 2 + LABEL_MARGIN;
        double stub = Port.STUB * RoutingGrid.SPACING;
        boolean isLast = index == segments.size() - 1;
        double first = half + (index == 0 ? stub : 0);
        double last = segment.length() - half - (isLast ? stub : 0);

        List<Candidate> candidates = new ArrayList<>();
        for (double position = first; position <= last; position += LABEL_STEP) {
            candidates.add(new Candidate(textAt(segment, position, size),
                    Math.abs(position - middle)));
        }

        return candidates;
    }

    private static Rect textAt(Segment segment, double position, Size size) {
        Point start = segment.start();
        Point end = segment.end();
        double length = segment.length();
        return Rect.centeredAt(start.x() + (end.x() - start.x()) * position / length,
                start.y() + (end.y() - start.y()) * position / length, size);
    }

    private boolean isFree(Rect text, Rect endText, List<Segment> otherParts) {
        if (!grid.isClear(text))
            return false;
        if (endText != null && text.overlaps(endText))
            return false;

        return !isTouchedBy(otherParts, text);
    }

    /**
     * The non-adjacent parts of the line that could pass by a label on the given segment.
     * Neighbouring ones are kept away by the space left at each corner.
     */
    private static List<Segment> otherParts(List<Segment> segments, int index) {
        List<Segment> others = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            if (Math.abs(i - index) >= 2)
                others.add(segments.get(i));
        }
        return others;
    }

    private static boolean isTouchedBy(List<Segment> segments, Rect text) {
        return segments.stream()
                .anyMatch(segment -> segment.surroundings(LINE_MARGIN).overlaps(text));
    }
}
