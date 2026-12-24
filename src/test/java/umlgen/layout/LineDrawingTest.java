package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class LineDrawingTest {
    private static final Line WALL = line("top", "bottom");
    private static final Line ACROSS = line("left", "right");

    /** Two boxes, with two others above and below the middle that a wall can connect. */
    private static LineDrawing drawing(double height) {
        Map<String, Rect> boxes = new LinkedHashMap<>();
        boxes.put("left", new Rect(40, 180, 100, 100));
        boxes.put("right", new Rect(360, 180, 100, 100));
        boxes.put("top", new Rect(200, 20, 100, 100));
        boxes.put("bottom", new Rect(200, 340, 100, 100));
        return new LineDrawing(500, height, boxes);
    }

    @Test
    void goesAroundWithoutCrossingWhereItCan() {
        LineDrawing drawing = drawing(700);
        assertTrue(drawing.draw(WALL, false));
        assertTrue(drawing.draw(ACROSS, false));
        assertEquals(0, drawing.crossings());
    }

    @Test
    void crossesOnlyWhenAskedAndOnlyOnce() {
        LineDrawing drawing = drawing(460);
        assertTrue(drawing.draw(WALL, false));
        assertFalse(drawing.draw(ACROSS, false));
        assertEquals(1, drawing.lineCount(), "a line without a way must not be kept");

        assertTrue(drawing.draw(ACROSS, true));
        assertEquals(1, drawing.crossings());
        DrawingRules.check(drawing.layout(), drawing.lines(), "across");
    }

    @Test
    void aRemovedLineLeavesItsSpaceToOthers() {
        LineDrawing drawing = drawing(460);
        drawing.draw(WALL, false);
        drawing.remove(0);
        assertTrue(drawing.draw(ACROSS, false));
        assertEquals(List.of(ACROSS), drawing.lines());
    }

    @Test
    void drawingAgainKeepsTheOldLinesIfThatIsNotBetter() {
        LineDrawing drawing = drawing(460);
        drawing.draw(WALL, false);
        drawing.draw(ACROSS, true);
        Layout before = drawing.layout();

        assertFalse(drawing.redraw(List.of(0, 1)));
        assertEquals(before, drawing.layout());
    }

    @Test
    void onlyLinesThatKeepNothingConnectedAreRemoved() {
        LineDrawing drawing = drawing(460);
        drawing.draw(WALL, false);
        drawing.draw(ACROSS, true);
        assertFalse(new LineRemover(drawing).removeBadLines(), "both are the only connection");

        drawing.draw(line("left", "top"), true);
        drawing.draw(line("top", "right"), true);
        assertTrue(new LineRemover(drawing).removeBadLines());
        assertFalse(drawing.lines().contains(ACROSS));
        assertEquals(0, drawing.crossings());
    }

    @Test
    void aNewBoxGetsAFreePlaceNearItsLine() {
        LineDrawing drawing = drawing(1200);
        drawing.draw(WALL, false);
        assertTrue(new BoxAdder(drawing).add(line("left", "copy"),
                new Box("copy", new Size(60, 20))));

        assertEquals(5, drawing.layout().boxes().size());
        assertEquals(0, drawing.crossings());
        DrawingRules.check(drawing.layout(), drawing.lines(), "new box");
    }

    @Test
    void aBoxWithoutRoomIsNotAdded() {
        LineDrawing drawing = drawing(460);
        assertFalse(new BoxAdder(drawing).add(line("left", "copy"),
                new Box("copy", new Size(480, 400))));
        assertEquals(4, drawing.layout().boxes().size());
    }

    @Test
    void trimmedBoxesStillReachTheirLines() {
        LineDrawing drawing = drawing(460);
        drawing.draw(WALL, false);
        List<Box> needed = List.of("left", "right", "top", "bottom").stream()
                .map(id -> new Box(id, new Size(100, 43))).toList();

        Layout trimmed = BoxTrimmer.trim(drawing.layout(), needed);

        assertEquals(new Rect(40, 180, 100, 50), trimmed.boxes().get(0), "nothing keeps it large");
        DrawingRules.check(trimmed, drawing.lines(), "trimmed");
        Point start = trimmed.routes().get(0).points().get(0);
        assertEquals(trimmed.boxes().get(2).bottom(), start.y(), "a line starts at its bottom");
    }

    private static Line line(String from, String to) {
        return new Line(from, to, null, null);
    }
}
