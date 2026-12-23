package umlgen.typst;

import java.util.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * Everything needed to write a diagram.
 *
 * @param drawn   relations shown as lines, in the same order as the routes of the layout
 * @param written texts for the other relations, by the class they are written in
 */
record Drawing(List<Relation> drawn, Map<ClassId, List<String>> written, Layout layout) {
    /** Added to the written relations, so that the page size also counts when there are few. */
    private static final int BASE_WRITTEN = 20;

    Drawing {
        if (drawn.size() != layout.routes().size()) {
            throw new IllegalArgumentException("every relation needs a route");
        }
    }

    /** How hard the diagram is to read: a large page and relations hidden in text make it worse. */
    double score() {
        int writtenCount = written.values().stream().mapToInt(List::size).sum();
        return layout.area() * (writtenCount + BASE_WRITTEN);
    }

    List<String> writtenIn(ClassModel model) {
        return written.getOrDefault(model.id(), List.of());
    }
}
