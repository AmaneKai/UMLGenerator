package umlgen.typst;

import java.util.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * Everything needed to write a diagram.
 *
 * @param drawn   relations shown as lines, in the same order as the routes of the layout
 * @param written the other relations, shown as text in the class they start from
 * @param crossings how often lines cross
 * @param groups    how many parts the lines leave the related classes in
 */
record Drawing(List<Relation> drawn, List<Relation> written, Layout layout, int crossings,
               int groups) {
    /** Added to the written relations, so that the page size also counts when there are few. */
    private static final int BASE_WRITTEN = 20;
    /** A crossing is as bad as this many written relations. */
    private static final int CROSSING_WEIGHT = 5;
    /** Related classes should never look unrelated. */
    private static final int GROUP_WEIGHT = 100;

    Drawing {
        if (drawn.size() != layout.routes().size()) {
            throw new IllegalArgumentException("every relation needs a route");
        }
    }

    /** How hard the diagram is to read: a large page and relations hidden in text make it worse. */
    double score() {
        return layout.area() * (written.size() + CROSSING_WEIGHT * crossings
                + GROUP_WEIGHT * groups + BASE_WRITTEN);
    }

    List<Relation> writtenIn(ClassModel model) {
        return written.stream().filter(relation -> relation.from().equals(model.id())).toList();
    }
}
