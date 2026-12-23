package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

class CrossingFreeLayoutTest {
    private static final int SEEDS = 200;
    private static final RandomStarts STARTS = new RandomStarts(0, 8);
    private static final Size MULTIPLICITY = new Size(23, 14);

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 10, 15, 20, 40})
    void randomDiagramsFollowTheRules(int boxCount) {
        IntStream.range(0, SEEDS).parallel().forEach(seed -> checkRandom(boxCount, seed));
    }

    private static void checkRandom(int boxCount, int seed) {
        Random random = new Random(seed);
        // With few lines everything fits, and the boxes are then moved closer together.
        int lineCount = seed % 2 == 0 ? 2 * boxCount : boxCount;
        LayoutInput input = new RandomDiagram(random).create(boxCount, lineCount);
        LinePriority[] choices = LinePriority.values();
        List<LinePriority> priorities = Stream
                .generate(() -> choices[random.nextInt(choices.length)])
                .limit(lineCount).toList();
        check(input, priorities, "size " + boxCount + ", seed " + seed);
    }

    @Test
    void manyLinesIntoOneSmallBoxStayApart() {
        List<Box> boxes = new ArrayList<>(List.of(new Box("hub", new Size(40, 40))));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            boxes.add(new Box("c" + i, new Size(80, 60)));
            lines.add(new Line("hub", "c" + i, null, MULTIPLICITY));
        }
        check(new LayoutInput(boxes, lines), samePriority(lines.size()), "hub");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void severalLoopsOnOneShortBoxStayApart(int loopCount) {
        Box box = new Box("node", new Size(80, 30));
        Line loop = new Line("node", "node", new Size(60, 14), MULTIPLICITY);
        check(new LayoutInput(List.of(box), Collections.nCopies(loopCount, loop)),
                samePriority(loopCount), loopCount + " loops");
    }

    @Test
    void linesNeedABoxAtBothEnds() {
        List<Box> boxes = List.of(new Box("a", new Size(80, 30)));
        List<Line> lines = List.of(new Line("a", "missing", null, null));
        assertThrows(IllegalArgumentException.class, () -> new LayoutInput(boxes, lines));
    }

    private static List<LinePriority> samePriority(int lineCount) {
        return Collections.nCopies(lineCount, LinePriority.IMPORTANT);
    }

    private static void check(LayoutInput input, List<LinePriority> priorities, String context) {
        RoutingAttempt attempt = CrossingFreeLayout.layout(input, priorities, STARTS);

        Layout all = attempt.layout();
        List<Route> routes = all.routes().stream().filter(Objects::nonNull).toList();
        assertEquals(input.lines().size(), routes.size() + attempt.missing().size(), context);
        assertFalse(routes.isEmpty(), context + ": no line was drawn");
        Layout drawn = new Layout(all.width(), all.height(), all.boxes(), routes);
        DrawingRules.check(drawn, context);
        DrawingRules.checkSpaceAroundBoxes(drawn, context);
        checkDetours(input, all, context);
    }

    private static void checkDetours(LayoutInput input, Layout layout, String context) {
        List<String> ids = input.boxes().stream().map(Box::id).toList();
        for (int i = 0; i < input.lines().size(); i++) {
            Line line = input.lines().get(i);
            Route route = layout.routes().get(i);
            if (route == null || line.isLoop()) continue;
            Rect from = layout.boxes().get(ids.indexOf(line.from()));
            Rect to = layout.boxes().get(ids.indexOf(line.to()));
            double longest = PathSearch.MOST_DETOUR * from.gapTo(to) + PathSearch.EXTRA_LENGTH;
            assertTrue(route.length() <= longest, "detour, " + context);
        }
    }
}
