package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

/** Lines may cross at right angles here, but nothing else may touch. */
class DiagramLayoutTest {
    private static final int SEEDS = 200;
    private static final int MAGNETIC_STARTS = 4;
    private static final Size MULTIPLICITY = new Size(23, 14);

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 10, 20, 40})
    void randomDiagramsFollowTheRules(int boxCount) {
        IntStream.range(0, SEEDS).parallel().forEach(seed -> {
            RandomDiagram diagram = new RandomDiagram(new Random(seed));
            checkBothStyles(diagram.create(boxCount, boxCount * 3 / 2),
                    "size " + boxCount + ", seed " + seed);
        });
    }

    @Test
    void manyLinesIntoOneSmallBoxStayApart() {
        List<Box> boxes = new ArrayList<>(List.of(new Box("hub", new Size(40, 40))));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            boxes.add(new Box("c" + i, new Size(80, 60)));
            lines.add(new Line("hub", "c" + i, null, MULTIPLICITY));
        }
        checkBothStyles(new LayoutInput(boxes, lines), "hub");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void severalLoopsOnOneShortBoxStayApart(int loopCount) {
        Box box = new Box("node", new Size(80, 30));
        Line loop = new Line("node", "node", new Size(60, 14), MULTIPLICITY);
        checkBothStyles(new LayoutInput(List.of(box), Collections.nCopies(loopCount, loop)),
                loopCount + " loops");
    }

    @Test
    void linesNeedABoxAtBothEnds() {
        List<Box> boxes = List.of(new Box("a", new Size(80, 30)));
        List<Line> lines = List.of(new Line("a", "missing", null, null));
        assertThrows(IllegalArgumentException.class, () -> new LayoutInput(boxes, lines));
    }

    private static void checkBothStyles(LayoutInput input, String context) {
        Layout layered = DiagramLayout.layout(input, LayoutStyle.LAYERED);
        DrawingRules.check(layered, context + ", layered");

        List<Layout> magnetic = MagneticLayout.layouts(input, MAGNETIC_STARTS);
        assertFalse(magnetic.isEmpty(), context + ": no magnetic layout has room for the lines");
        for (Layout layout : magnetic) {
            DrawingRules.check(layout, context + ", magnetic");
            DrawingRules.checkSpaceAroundBoxes(layout, context + ", magnetic");
        }
    }
}
