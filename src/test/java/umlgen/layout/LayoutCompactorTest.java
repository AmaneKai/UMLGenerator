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
}
