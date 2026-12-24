package umlgen.typst;

import java.util.*;

import umlgen.layout.*;

/**
 * Everything needed to write a diagram.
 *
 * @param lines  one for each relation, in the same order as the routes of the layout
 * @param copies small boxes, which come after those of all classes in the layout
 */
record Drawing(List<RelationLine> lines, List<ClassCopy> copies, Layout layout) {
    Drawing {
        if (lines.size() != layout.routes().size())
            throw new IllegalArgumentException("every relation needs a route");
    }

    /** Where the line is interrupted, because one that matters more crosses it. */
    List<Point> gaps(int number) {
        List<Point> gaps = new ArrayList<>();
        for (int other = 0; other < lines.size(); other++) {
            int difference = lines.get(number).strength() - lines.get(other).strength();
            if (other == number || difference > 0) continue;

            // Of two equal lines it is always the horizontal one, so that there is one rule.
            layout.routes().get(number).crossingsWith(layout.routes().get(other)).stream()
                    .filter(crossing -> difference < 0 || crossing.isLevel())
                    .map(Route.Crossing::place).forEach(gaps::add);
        }
        return gaps;
    }
}
