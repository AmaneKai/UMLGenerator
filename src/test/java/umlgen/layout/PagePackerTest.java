package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class PagePackerTest {
    private static final Rect FIRST_BOX = new Rect(10, 10, 80, 80);

    @Test
    void movesBoxesAndLinesTogether() {
        Route route = new Route(List.of(new Point(20, 90), new Point(20, 95)), null, null);
        Layout small = new Layout(100, 100, List.of(FIRST_BOX), List.of(route));
        Layout high = new Layout(100, 300, List.of(new Rect(10, 10, 80, 280)), List.of());

        Layout page = PagePacker.pack(List.of(small, high), 0);

        // The highest part comes first, but the boxes keep their order.
        assertEquals(new Rect(110, 10, 80, 80), page.boxes().get(0));
        assertEquals(new Rect(10, 10, 80, 280), page.boxes().get(1));
        assertEquals(new Point(120, 90), page.routes().get(0).points().get(0));
        assertEquals(200, page.width());
        assertEquals(300, page.height());
    }

    @Test
    void looseBoxesDoNotOverlapAndMakeACompactPage() {
        Layout page = PagePacker.packBoxes(Collections.nCopies(30, new Size(97, 53)), 0);

        for (Rect box : page.boxes()) {
            assertTrue(box.right() < page.width() && box.bottom() < page.height());
            assertEquals(1, page.boxes().stream().filter(other -> overlap(box, other)).count());
        }
        assertTrue(page.width() < 2 * page.height() && page.height() < 2 * page.width());
    }

    @Test
    void anEmptyListGivesAnEmptyPage() {
        assertEquals(new Layout(0, 0, List.of(), List.of()), PagePacker.pack(List.of(), 0));
        assertEquals(new Layout(0, 0, List.of(), List.of()), PagePacker.packBoxes(List.of(), 0));
    }

    @Test
    void packBoxesRespectsLeastWidthWithoutOvershootingMargin() {
        Layout page = PagePacker.packBoxes(Collections.nCopies(6, new Size(100, 40)), 500);
        assertTrue(page.width() <= 500, "width " + page.width() + " exceeded leastWidth 500");
    }

    private static boolean overlap(Rect box, Rect other) {
        return box.x() < other.right() && other.x() < box.right()
                && box.y() < other.bottom() && other.y() < box.bottom();
    }
}
