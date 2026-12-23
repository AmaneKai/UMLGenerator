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
                + "curve.line((50.00pt, 50.00pt))", LinePath.of(corner));
    }
}
