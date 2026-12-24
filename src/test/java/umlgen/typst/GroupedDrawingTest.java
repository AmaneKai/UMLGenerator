package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;

import umlgen.layout.*;
import umlgen.model.*;

class GroupedDrawingTest {
    /** Two pairs and two loose classes, mixed, and each with a name of another length. */
    @Test
    void everyBoxAndLineBelongsToItsOwnClass() {
        List<ClassModel> classes = IntStream.range(0, 6).mapToObj(number -> model(
                "Class" + "WithALongName".repeat(number))).toList();
        List<Relation> relations = List.of(uses(classes.get(4), classes.get(0)),
                uses(classes.get(1), classes.get(5)));

        Drawing drawing = GroupedDrawing.of(new ClassDiagram(classes, relations));

        List<Rect> boxes = drawing.layout().boxes();
        for (int i = 0; i < classes.size(); i++) {
            double needed = new ClassBlock(classes.get(i)).box().size().width();
            assertTrue(boxes.get(i).width() >= needed);
            if (i > 0) assertTrue(boxes.get(i).width() > boxes.get(i - 1).width());
        }
        List<Relation> drawn = drawing.lines().stream().map(RelationLine::getRelation).toList();
        assertEquals(Set.copyOf(relations), Set.copyOf(drawn));
        for (int i = 0; i < relations.size(); i++) {
            Relation relation = drawn.get(i);
            List<Point> points = drawing.layout().routes().get(i).points();
            assertTouches(boxes.get(indexOf(classes, relation.from())), points.get(0));
            assertTouches(boxes.get(indexOf(classes, relation.to())),
                    points.get(points.size() - 1));
        }
    }

    @Test
    void aDiagramWithoutClassesIsEmpty() {
        assertEquals(List.of(), GroupedDrawing.of(new ClassDiagram(List.of(), List.of())).lines());
    }

    private static void assertTouches(Rect box, Point point) {
        assertTrue(point.x() >= box.x() && point.x() <= box.x() + box.width()
                && point.y() >= box.y() && point.y() <= box.y() + box.height());
    }

    private static int indexOf(List<ClassModel> classes, ClassId id) {
        return classes.stream().map(ClassModel::id).toList().indexOf(id);
    }

    private static ClassModel model(String name) {
        return new ClassModel(new ClassId(name), name, null, false, List.of(), List.of());
    }

    private static Relation uses(ClassModel from, ClassModel to) {
        return new Relation(Relation.Kind.DEPENDENCY, from.id(), to.id(), null);
    }
}
