package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.*;

/** Draws lines again that cross others or take a long way, now that all of them are known. */
@RequiredArgsConstructor
class LineImprover {
    private static final int MOST_ROUNDS = 10;
    /** A line this much longer than the gap between its boxes is worth another try. */
    private static final double DETOUR = 1.6;
    private static final int DETOUR_ADDED = 200;

    private final LineDrawing drawing;

    void improve() {
        for (int round = 0; round < MOST_ROUNDS; round++) {
            boolean hasImproved = false;
            for (List<Integer> group : worstFirst())
                hasImproved |= drawing.redraw(nearestFirst(group));
            if (!hasImproved)
                return;
        }
    }

    private List<List<Integer>> worstFirst() {
        record Group(List<Integer> lines, int crossings) {}
        return groups().stream()
                .map(group -> new Group(group, group.stream().mapToInt(drawing::crossings).sum()))
                .filter(group -> group.crossings() > 0
                        || group.lines().stream().anyMatch(this::isDetour))
                .sorted(Comparator.comparing(group -> -group.crossings()))
                .map(Group::lines).toList();
    }

    /** The numbers of lines, with those of one trunk together, since they hold each other. */
    private Collection<List<Integer>> groups() {
        Map<Object, List<Integer>> groups = new LinkedHashMap<>();
        for (int number = 0; number < drawing.lineCount(); number++) {
            String trunk = drawing.line(number).trunk();
            Object key = trunk == null ? number : trunk;
            groups.computeIfAbsent(key, unused -> new ArrayList<>()).add(number);
        }
        return groups.values();
    }

    private List<Integer> nearestFirst(List<Integer> group) {
        return group.stream().sorted(Comparator.comparingDouble(drawing::gap)).toList();
    }

    private boolean isDetour(int number) {
        return drawing.length(number) > DETOUR * drawing.gap(number) + DETOUR_ADDED;
    }
}
