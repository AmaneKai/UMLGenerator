package umlgen.layout;

import java.util.*;

/** What to lay out. Every line has to connect boxes from the list. */
public record LayoutInput(List<Box> boxes, List<Line> lines) {
    public LayoutInput {
        boxes = List.copyOf(boxes);
        lines = List.copyOf(lines);

        Set<String> ids = new HashSet<>();
        for (Box box : boxes) {
            if (!ids.add(box.id()))
                throw new IllegalArgumentException("two boxes named " + box.id());
        }

        for (Line line : lines) {
            if (!ids.contains(line.above()) || !ids.contains(line.below()))
                throw new IllegalArgumentException("no box for one end of " + line);
        }
    }
}
