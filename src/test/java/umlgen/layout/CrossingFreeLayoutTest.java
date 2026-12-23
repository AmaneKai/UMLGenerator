package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;

class CrossingFreeLayoutTest {
    private static final int SEEDS = 200;
    private static final int BOX_COUNT = 15;
    private static final RandomStarts STARTS = new RandomStarts(0, 8);

    @Test
    void noLinesCrossOrMakeDetours() {
        IntStream.range(0, SEEDS).parallel().forEach(CrossingFreeLayoutTest::check);
    }

    private static void check(int seed) {
        String context = "seed " + seed;
        Random random = new Random(seed);
        // With few lines everything fits, and the boxes are then moved closer together.
        int lineCount = seed % 2 == 0 ? 2 * BOX_COUNT : BOX_COUNT;
        LayoutInput input = new RandomDiagram(random).create(BOX_COUNT, lineCount);
        LinePriority[] choices = LinePriority.values();
        List<LinePriority> priorities = Stream
                .generate(() -> choices[random.nextInt(choices.length)])
                .limit(lineCount).toList();

        RoutingAttempt attempt = CrossingFreeLayout.layout(input, priorities, STARTS);

        Layout all = attempt.layout();
        List<Route> routes = all.routes().stream().filter(Objects::nonNull).toList();
        assertEquals(lineCount, routes.size() + attempt.missing().size(), context);
        Layout drawn = new Layout(all.width(), all.height(), all.boxes(), routes);
        assertEquals(0, drawn.crossings(), "crossings, " + context);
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
            Rect from = layout.boxes().get(ids.indexOf(line.above()));
            Rect to = layout.boxes().get(ids.indexOf(line.below()));
            double longest = PathSearch.MOST_DETOUR * from.gapTo(to) + PathSearch.EXTRA_LENGTH;
            assertTrue(route.length() <= longest, "detour, " + context);
        }
    }
}
