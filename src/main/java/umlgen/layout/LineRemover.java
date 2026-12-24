package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.*;

/**
 * Takes away lines that cross others or go far around, as long as other lines still connect their
 * boxes. They can then lead to a new box instead.
 */
@RequiredArgsConstructor
class LineRemover {
    private static final double LONG_WAY = 2.5;
    private static final int LONG_WAY_ADDED = 600;

    private final LineDrawing drawing;

    /** Returns whether there were any. */
    boolean removeBadLines() {
        boolean hasRemoved = false;
        OptionalInt worst = worst();
        while (worst.isPresent()) {
            drawing.remove(worst.getAsInt());
            hasRemoved = true;
            worst = worst();
        }
        return hasRemoved;
    }

    private OptionalInt worst() {
        return IntStream.range(0, drawing.lineCount())
                .filter(number -> isRemovable(drawing.line(number)))
                .filter(number -> drawing.crossings(number) > 0 || isLongWay(number))
                .filter(this::isConnectedWithout)
                .boxed().max(Comparator.comparingDouble(drawing::cost))
                .map(OptionalInt::of).orElse(OptionalInt.empty());
    }

    /** Other lines may end on one with a trunk. */
    private static boolean isRemovable(Line line) {
        return line.trunk() == null && !line.isLoop();
    }

    private boolean isLongWay(int number) {
        return drawing.length(number) > LONG_WAY * drawing.gap(number) + LONG_WAY_ADDED;
    }

    private boolean isConnectedWithout(int number) {
        Map<String, List<String>> neighbors = new HashMap<>();
        for (int other = 0; other < drawing.lineCount(); other++) {
            if (other == number) continue;
            Line line = drawing.line(other);
            neighbors.computeIfAbsent(line.from(), id -> new ArrayList<>()).add(line.to());
            neighbors.computeIfAbsent(line.to(), id -> new ArrayList<>()).add(line.from());
        }

        Line line = drawing.line(number);
        Set<String> reached = new HashSet<>(Set.of(line.from()));
        Deque<String> open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            neighbors.getOrDefault(open.pop(), List.of()).stream()
                    .filter(reached::add).forEach(open::push);
        }
        return reached.contains(line.to());
    }
}
