package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class LayoutCompactorTest {
    private static final Size SIZE = new Size(100, 100);

    @Test
    void takesOutEmptySpaceBetweenBoxes() {
        Layout wide = new Layout(2000, 300,
                List.of(new Rect(300, 100, 100, 100), new Rect(1700, 100, 100, 100)), List.of());
        LayoutInput content = new LayoutInput(
                List.of(new Box("a", SIZE), new Box("b", SIZE)), List.of());

        Layout compact = LayoutCompactor.compact(wide, content);

        assertEquals(new Rect(60, 60, 100, 100), compact.boxes().get(0));
        assertEquals(new Rect(220, 60, 100, 100), compact.boxes().get(1));
        assertEquals(380, compact.width());
        assertEquals(220, compact.height());
    }

    @Test
    void anEmptyLayoutStaysEmpty() {
        Layout empty = new Layout(0, 0, List.of(), List.of());
        assertEquals(empty, LayoutCompactor.compact(empty, new LayoutInput(List.of(), List.of())));
    }

    @Test
    void theContentHasToMatch() {
        Layout empty = new Layout(0, 0, List.of(), List.of());
        LayoutInput other = new LayoutInput(List.of(new Box("a", SIZE)), List.of());
        assertThrows(IllegalArgumentException.class, () -> LayoutCompactor.compact(empty, other));
    }

    @Test
    void preservesExactHeadSpaceAndFiniteCoordinatesAcrossRounds() {
        Rect a = new Rect(100, 100, 100, 80);
        Rect b = new Rect(400, 100, 100, 80);
        // Include a redundant collinear point on a horizontal line to verify no -Infinity moves.
        Route route = new Route(List.of(
                new Point(200, 140), new Point(300, 140), new Point(400, 140)),
                new Rect(280, 134, 40, 12), new Rect(370, 120, 20, 12));
        Layout layout = new Layout(600, 300, List.of(a, b), List.of(route));
        LayoutInput content = new LayoutInput(
                List.of(new Box("a", SIZE), new Box("b", SIZE)),
                List.of(new Line("a", "b", new Size(40, 12), new Size(20, 12))));

        Layout compact = LayoutCompactor.compact(layout, content);
        for (Point p : compact.routes().get(0).points()) {
            assertTrue(Double.isFinite(p.x()) && Double.isFinite(p.y()), "non-finite point " + p);
        }
        // Port.headSpace on non-grid coordinates must not snap to multiples of 10.
        Rect head = Port.headSpace(new Point(104, 100), new Point(124, 100));
        assertEquals(105, head.x(), 0.001);
    }
}
