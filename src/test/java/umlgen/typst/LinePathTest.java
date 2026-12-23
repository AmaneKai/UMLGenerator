package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.layout.*;

class LinePathTest {
    private static final List<Point> HORIZONTAL = List.of(new Point(0, 50), new Point(100, 50));
    private static final List<Point> VERTICAL = List.of(new Point(40, 0), new Point(40, 100));

    @Test
    void onlyTheHorizontalLineJumps() {
        assertEquals("curve.move((0.00pt, 50.00pt)), curve.line((36.00pt, 50.00pt)), "
                + "curve.cubic((36.00pt, 44.67pt), (44.00pt, 44.67pt), (44.00pt, 50.00pt)), "
                + "curve.line((100.00pt, 50.00pt))", LinePath.of(HORIZONTAL, List.of(VERTICAL)));
        assertFalse(LinePath.of(VERTICAL, List.of(HORIZONTAL)).contains("cubic"));
    }

    @Test
    void cornersAreSquare() {
        List<Point> corner = List.of(new Point(0, 0), new Point(0, 50), new Point(50, 50));
        assertEquals("curve.move((0.00pt, 0.00pt)), curve.line((0.00pt, 50.00pt)), "
                + "curve.line((50.00pt, 50.00pt))",
                LinePath.of(corner, List.of()));
    }
}
