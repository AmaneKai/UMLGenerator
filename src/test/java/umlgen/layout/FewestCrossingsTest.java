package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

class FewestCrossingsTest {
    private static final int SEEDS = 12;
    private static final int GAP = 100;
    private static final Size MULTIPLICITY = new Size(23, 14);

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 10, 20, 30})
    void randomDiagramsFollowTheRules(int boxCount) {
        for (int seed = 0; seed < SEEDS; seed++) {
            int lineCount = seed % 2 == 0 ? 2 * boxCount : boxCount;
            check(new RandomDiagram(new Random(seed)).create(boxCount, lineCount),
                    "size " + boxCount + ", seed " + seed);
        }
    }

    @Test
    void manyLinesIntoOneSmallBoxStayApart() {
        List<Box> boxes = new ArrayList<>(List.of(new Box("hub", new Size(40, 40))));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            boxes.add(new Box("c" + i, new Size(80, 60)));
            lines.add(new Line("hub", "c" + i, null, MULTIPLICITY));
        }
        check(new LayoutInput(boxes, lines), "hub");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void severalLoopsOnOneShortBoxStayApart(int loopCount) {
        Box box = new Box("node", new Size(80, 30));
        List<Line> loops = IntStream.range(0, loopCount).mapToObj(number ->
                new Line("node", "node", new Size(60, 14), MULTIPLICITY)).toList();
        check(new LayoutInput(List.of(box), loops), loopCount + " loops");
    }

    @Test
    void theSameInputGivesTheSameDrawing() {
        LayoutInput input = new RandomDiagram(new Random(1)).create(15, 25);
        assertEquals(FewestCrossings.draw(input, List.of(), GAP).layout(),
                FewestCrossings.draw(input, List.of(), GAP).layout());
    }

    @Test
    void linesNeedABoxAtBothEnds() {
        List<Box> boxes = List.of(new Box("a", new Size(80, 30)));
        List<Line> lines = List.of(new Line("a", "missing", null, null));
        assertThrows(IllegalArgumentException.class, () -> new LayoutInput(boxes, lines));
    }

    @Test
    void handlesEmptySingleZeroSizeAndExtras() {
        Layout empty = FewestCrossings.draw(new LayoutInput(List.of(), List.of()),
                List.of(), GAP).layout();
        assertEquals(List.of(), empty.boxes());
        assertEquals(List.of(), empty.routes());

        LayoutInput tiny = new LayoutInput(
                List.of(new Box("a", new Size(0, 0)), new Box("b", new Size(10, 10))),
                List.of(new Line("a", "b", null, null)));
        LineDrawing drawn = FewestCrossings.draw(tiny,
                List.of(new Line("b", "a", null, null)), GAP);
        assertFalse(drawn.lines().isEmpty());
        DrawingRules.check(drawn.layout(), drawn.lines(), "tiny boxes");

        assertThrows(IllegalArgumentException.class,
                () -> FewestCrossings.draw(tiny, List.of(), -1));
    }

    /** Also takes out the empty space, which must not break any rule or add a crossing. */
    private static void check(LayoutInput input, String context) {
        LineDrawing drawing = FewestCrossings.draw(input, List.of(), GAP);
        Layout layout = drawing.layout();
        assertFalse(drawing.lines().isEmpty(), context + ": no line was drawn");
        DrawingRules.check(layout, drawing.lines(), context);
        DrawingRules.checkSpaceAroundBoxes(layout, context);

        LayoutInput drawn = new LayoutInput(input.boxes(), drawing.lines());
        Layout compact = LayoutCompactor.compact(layout, drawn);
        DrawingRules.check(compact, drawing.lines(), context + ", compact");
        assertTrue(compact.width() <= layout.width() && compact.height() <= layout.height(),
                context + ": compact layout is larger");
        assertEquals(crossings(layout), crossings(compact), context + ": other crossings");
    }

    private static int crossings(Layout layout) {
        return layout.routes().stream().mapToInt(route -> layout.routes().stream()
                .mapToInt(other -> route.crossingsWith(other).size()).sum()).sum() / 2;
    }
}
