package umlgen.layout;

import java.util.*;

import lombok.experimental.*;

/** Tries many layouts and keeps the one with the least wasted space and the fewest crossings. */
@UtilityClass
public class DiagramLayout {
    // Parents on top is the usual way to draw UML, so anything else has to be clearly better.
    private static final double MAGNETIC_PENALTY = 1.3;
    private static final double COLUMNS_PENALTY = 1.15;
    /** Large enough that a layout breaking the drawing rules only wins if all of them do. */
    private static final double BROKEN_RULE_PENALTY = 1e6;
    /** Added to the crossings, so that the page size also counts when there are few. */
    private static final int BASE_CROSSINGS = 20;

    private record Candidate(Layout layout, double score) {}

    /** For {@link LayoutStyle#NO_CROSSINGS}, use {@link CrossingFreeLayout}. */
    public static Layout layout(LayoutInput input, LayoutStyle style) {
        if (style == LayoutStyle.NO_CROSSINGS)
            throw new IllegalArgumentException("use CrossingFreeLayout for " + style);

        List<Candidate> candidates = new ArrayList<>();
        if (style != LayoutStyle.LAYERED) {
            for (Layout layout : MagneticLayout.layouts(input)) {
                candidates.add(new Candidate(layout, score(layout) * MAGNETIC_PENALTY));
            }
        }

        if (style != LayoutStyle.MAGNETIC || candidates.isEmpty()) {
            for (LayeredLayout.Arranged arranged : LayeredLayout.layouts(input)) {
                double penalty = arranged.inColumns() ? COLUMNS_PENALTY : 1;
                Layout layout = arranged.layout();
                candidates.add(new Candidate(layout, score(layout) * penalty));
            }
        }

        return Collections.min(candidates, Comparator.comparingDouble(Candidate::score)).layout();
    }

    private static double score(Layout layout) {
        double score = layout.area() * (layout.crossings() + BASE_CROSSINGS);
        return layout.hasLineThroughBoxOrText() ? score * BROKEN_RULE_PENALTY : score;
    }
}
