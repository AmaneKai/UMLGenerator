package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class LineAdderTest {
    private static final Size SIZE = new Size(100, 100);
    private static final List<Box> BOXES = List.of(new Box("left", SIZE), new Box("right", SIZE),
            new Box("top", SIZE), new Box("bottom", SIZE));
    /** Two boxes with a line between two other ones, which reaches from edge to edge. */
    private static final Layout WALL = new Layout(500, 460,
            List.of(new Rect(40, 180, 100, 100), new Rect(360, 180, 100, 100),
                    new Rect(200, 20, 100, 100), new Rect(200, 340, 100, 100)),
            List.of(new Route(List.of(new Point(250, 120), new Point(250, 340)), null, null)));

    @Test
    void goesAroundWithoutCrossingWhereItCan() {
        Layout roomy = new Layout(500, 700, WALL.boxes(), WALL.routes());

        Route route = new LineAdder(BOXES, roomy).find(line("left", "right")).orElseThrow();

        assertEquals(0, route.crossingsWith(WALL.routes().get(0)));
    }

    @Test
    void crossesOnlyWhenAskedAndOnlyOnce() {
        LineAdder adder = new LineAdder(BOXES, WALL);
        assertTrue(adder.find(line("left", "right")).isEmpty());

        Route route = adder.findAcross(line("left", "right")).orElseThrow();
        assertEquals(1, adder.crossings(route));
        adder.add(route);
        assertEquals(List.of(WALL.routes().get(0), route), adder.layout().routes());
    }

    @Test
    void trimmedBoxesStillReachTheirLines() {
        List<Box> needed = BOXES.stream().map(box -> new Box(box.id(), new Size(100, 43))).toList();

        List<Rect> trimmed = BoxTrimmer.trim(WALL, needed).boxes();

        assertEquals(new Rect(40, 180, 100, 50), trimmed.get(0), "nothing keeps it large");
        assertEquals(WALL.boxes().get(2), trimmed.get(2), "a line starts at its bottom");
        assertEquals(new Rect(200, 340, 100, 50), trimmed.get(3), "its line ends at the top");
    }

    private static Line line(String from, String to) {
        return new Line(from, to, null, null);
    }
}
