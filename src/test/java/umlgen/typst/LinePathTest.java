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

    @Test
    void overlappingAndDuplicateGapsMergeWithoutBacktracking() {
        List<Point> level = List.of(new Point(0, 0), new Point(100, 0));
        assertEquals("curve.move((0.00pt, 0.00pt)), curve.line((35.00pt, 0.00pt)), "
                + "curve.move((49.00pt, 0.00pt)), curve.line((100.00pt, 0.00pt))",
                LinePath.of(level, List.of(new Point(40, 0), new Point(40, 0), new Point(44, 0))));
    }

    @Test
    void ignoresZeroLengthSegmentsAndRejectsTooFewPoints() {
        List<Point> repeated = List.of(new Point(10, 10), new Point(10, 10), new Point(50, 10));
        assertFalse(LinePath.of(repeated, List.of(new Point(10, 10))).contains("NaN"));
        assertThrows(IllegalArgumentException.class, () -> LinePath.of(List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> LinePath.of(List.of(new Point(0, 0)), List.of()));
    }
}
