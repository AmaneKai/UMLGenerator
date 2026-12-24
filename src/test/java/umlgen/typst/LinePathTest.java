package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.layout.*;

class LinePathTest {
    @Test
    void cornersAreSquare() {
        List<Point> corner = List.of(new Point(0, 0), new Point(0, 50), new Point(50, 50));
        assertEquals("curve.move((0.00pt, 0.00pt)), curve.line((0.00pt, 50.00pt)), "
                + "curve.line((50.00pt, 50.00pt))", LinePath.of(corner, List.of()));
    }

    @Test
    void theLineIsInterruptedWhereAnotherOneCrosses() {
        List<Point> level = List.of(new Point(100, 0), new Point(0, 0));
        assertEquals("curve.move((100.00pt, 0.00pt)), curve.line((65.00pt, 0.00pt)), "
                + "curve.move((55.00pt, 0.00pt)), curve.line((0.00pt, 0.00pt))",
                LinePath.of(level, List.of(new Point(60, 0), new Point(60, 40))));
    }
}
