package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

/**
 * Places boxes and draws lines between them so that few lines cross. How well that goes depends on
 * where the boxes start, so it is tried several times.
 */
@UtilityClass
public class FewestCrossings {
    private static final int STARTS = 16;
    /** Drawing lines is slow, so that is only done for the most promising placements. */
    private static final int DRAWN = 6;
    /** How far apart boxes settle at first. */
    private static final double REST_DISTANCE = 420;
    /** A line that is left out is as bad as this many crossings. */
    private static final int MISSING_WEIGHT = 3;
    /** Room around everything for lines and for boxes that are added later. */
    private static final int OUTER_SPACE = 500;

    /**
     * Lines that would cross others may be left out, but the same boxes stay connected.
     *
     * @param extras lines that are only drawn where they cross nothing
     * @param gap    least space between boxes
     */
    public static LineDrawing draw(LayoutInput input, List<Line> extras, int gap) {
        if (gap < 0)
            throw new IllegalArgumentException("gap cannot be negative: " + gap);
        if (input.boxes().isEmpty())
            return new LineDrawing(0, 0, Map.of());

        BoxGraph graph = new BoxGraph(input, extras);
        return IntStream.range(0, STARTS).parallel()
                .mapToObj(seed -> shuffled(graph, gap, seed))
                .sorted(Comparator.comparingInt(BoxShuffler::crossings))
                .limit(DRAWN).toList().parallelStream()
                .map(shuffler -> draw(input, extras, graph, shuffler.centers()))
                .min(Comparator.comparingInt(drawing -> drawing.crossings()
                        + MISSING_WEIGHT * missing(drawing, input).size()))
                .orElseThrow();
    }

    private static BoxShuffler shuffled(BoxGraph graph, int gap, int seed) {
        MagneticField field = new MagneticField(graph);
        Centers settled = field.settle(new Random(seed), REST_DISTANCE);
        BoxShuffler shuffler = new BoxShuffler(graph, field.separate(settled, gap), gap,
                new Random(seed));
        shuffler.shuffle();
        return shuffler;
    }

    private static LineDrawing draw(LayoutInput input, List<Line> extras, BoxGraph graph,
                                    Centers centers) {
        List<Rect> places = centers.toBoxes(graph, OUTER_SPACE);
        Map<String, Rect> boxes = new LinkedHashMap<>();
        for (int box = 0; box < places.size(); box++)
            boxes.put(input.boxes().get(box).id(), places.get(box));
        double width = places.stream().mapToDouble(Rect::right).max().orElse(0);
        double height = places.stream().mapToDouble(Rect::bottom).max().orElse(0);
        LineDrawing drawing = new LineDrawing(width + OUTER_SPACE, height + OUTER_SPACE, boxes);

        shortestFirst(input.lines(), drawing).forEach(line -> drawing.draw(line, true));
        LineImprover improver = new LineImprover(drawing);
        improver.improve();
        // There may be room now.
        missing(drawing, input).forEach(line -> drawing.draw(line, true));
        if (new LineRemover(drawing).removeBadLines())
            improver.improve();
        shortestFirst(extras, drawing).forEach(line -> drawing.draw(line, false));
        return drawing;
    }

    /** Short lines have the least choice, so they go first. Loops have none at all. */
    private static List<Line> shortestFirst(List<Line> lines, LineDrawing drawing) {
        return lines.stream().sorted(Comparator.comparing((Line line) -> !line.isLoop())
                .thenComparingDouble(line -> drawing.box(line.from())
                        .gapTo(drawing.box(line.to())))).toList();
    }

    private static List<Line> missing(LineDrawing drawing, LayoutInput input) {
        // By identity, since two lines can have the same ends and texts.
        Set<Line> drawn = Collections.newSetFromMap(new IdentityHashMap<>());
        drawn.addAll(drawing.lines());
        return input.lines().stream().filter(line -> !drawn.contains(line)).toList();
    }
}
