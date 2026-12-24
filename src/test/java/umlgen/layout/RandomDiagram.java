package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import lombok.*;

/** Makes diagrams with boxes, lines and texts of random sizes. The same seed gives the same one. */
@RequiredArgsConstructor
class RandomDiagram {
    private static final double TEXT_HEIGHT = 14;
    private static final Size ONE = new Size(7, TEXT_HEIGHT);
    private static final Size MANY = new Size(23, TEXT_HEIGHT);

    private final Random random;

    LayoutInput create(int boxCount, int lineCount) {
        List<Box> boxes = IntStream.range(0, boxCount)
                .mapToObj(number -> new Box("c" + number, randomSize()))
                .toList();
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < lineCount; i++) {
            Size label = random.nextBoolean() ? randomLabel() : null;
            Size end = random.nextBoolean() ? randomMultiplicity() : null;
            String from = randomId(boxCount);
            String to = randomId(boxCount);
            boolean mayJoin = end == null && !from.equals(to) && random.nextBoolean();
            lines.add(new Line(from, to, label, end, mayJoin ? "into " + to : null));
        }
        return new LayoutInput(boxes, lines);
    }

    private Size randomLabel() {
        return new Size(20 + random.nextInt(100), TEXT_HEIGHT);
    }

    private Size randomMultiplicity() {
        return random.nextBoolean() ? ONE : MANY;
    }

    private Size randomSize() {
        return new Size(60 + random.nextInt(300), 40 + random.nextInt(300));
    }

    private String randomId(int boxCount) {
        return "c" + random.nextInt(boxCount);
    }
}
