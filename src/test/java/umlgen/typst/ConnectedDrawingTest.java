package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;

import umlgen.layout.*;
import umlgen.model.*;

class ConnectedDrawingTest {
    /** This many classes that are all related cannot be drawn without crossings or copies. */
    private static final int FEW = 5;
    private static final int CLASSES = 8;

    @Test
    void copiesAvoidCrossings() {
        ClassDiagram diagram = allRelated(FEW, Relation.Kind.DEPENDENCY);
        Drawing drawing = ConnectedDrawing.of(diagram);

        assertEquals(count(diagram.relations()), count(relations(drawing)));
        assertFalse(drawing.copies().isEmpty(), "everything fits, so nothing was tested");
        assertEquals(0, gaps(drawing));
    }

    @Test
    void fieldsKeepTheirMultiplicityAtACopy() {
        ClassDiagram diagram = allRelated(CLASSES, Relation.Kind.COMPOSITION);
        Drawing drawing = ConnectedDrawing.of(diagram);

        assertEquals(count(diagram.relations()), count(relations(drawing)));
        assertFalse(drawing.copies().isEmpty(), "everything fits, so nothing was tested");
        for (int i = 0; i < drawing.lines().size(); i++) {
            Route route = drawing.layout().routes().get(i);
            assertNotNull(route.end(), "no multiplicity");
            assertFalse(route.joins(), "lines of fields must not share a line");
        }
    }

    @Test
    void nothingIsLostAroundACrowdedClass() {
        List<Relation> relations = new ArrayList<>();
        for (int number = 1; number <= 25; number++)
            relations.add(relation(Relation.Kind.ASSOCIATION, 0, number));
        relations.addAll(Collections.nCopies(5, relation(Relation.Kind.AGGREGATION, 0, 0)));

        Drawing drawing = ConnectedDrawing.of(diagram(26, relations));

        assertEquals(count(relations), count(relations(drawing)));
    }

    @Test
    void inheritanceNeverLeadsToACopy() {
        List<Relation> relations = new ArrayList<>();
        for (int child = 0; child < CLASSES; child++)
            for (int parent = 0; parent < 3; parent++)
                relations.add(relation(Relation.Kind.IMPLEMENTATION, child, CLASSES + parent));
        Drawing drawing = ConnectedDrawing.of(diagram(CLASSES + 3, relations));

        assertEquals(count(relations), count(relations(drawing)));
        assertEquals(List.of(), drawing.copies());
        assertTrue(drawing.layout().routes().stream().anyMatch(Route::joins), "nothing is shared");
    }

    @Test
    void theWeakerOfTwoCrossingLinesIsInterrupted() {
        Route level = new Route(List.of(new Point(0, 50), new Point(100, 50)), null, null);
        Route upright = new Route(List.of(new Point(50, 0), new Point(50, 100)), null, null);
        Layout layout = new Layout(100, 100, List.of(), List.of(level, upright));
        RelationLine parent = RelationLine.toClass(relation(Relation.Kind.INHERITANCE, 0, 1));
        RelationLine use = RelationLine.toClass(relation(Relation.Kind.DEPENDENCY, 0, 1));

        Drawing different = new Drawing(List.of(parent, use), List.of(), layout);
        assertEquals(List.of(), different.gaps(0));
        assertEquals(List.of(new Point(50, 50)), different.gaps(1));

        Drawing equal = new Drawing(List.of(use, use), List.of(), layout);
        assertEquals(List.of(new Point(50, 50)), equal.gaps(0));
        assertEquals(List.of(), equal.gaps(1));
    }

    private static int gaps(Drawing drawing) {
        return IntStream.range(0, drawing.lines().size())
                .map(line -> drawing.gaps(line).size()).sum();
    }

    private static List<Relation> relations(Drawing drawing) {
        return drawing.lines().stream().map(RelationLine::getRelation).toList();
    }

    private static Map<Relation, Long> count(List<Relation> relations) {
        return relations.stream()
                .collect(Collectors.groupingBy(relation -> relation, Collectors.counting()));
    }

    private static ClassDiagram allRelated(int classCount, Relation.Kind kind) {
        List<Relation> relations = new ArrayList<>();
        for (int from = 0; from < classCount; from++)
            for (int to = from + 1; to < classCount; to++)
                relations.add(relation(kind, from, to));
        return diagram(classCount, relations);
    }

    private static ClassDiagram diagram(int classCount, List<Relation> relations) {
        List<ClassModel> classes = IntStream.range(0, classCount).mapToObj(number ->
                new ClassModel(id(number), "Class" + number, null, false, List.of(), List.of()))
                .toList();
        return new ClassDiagram(classes, relations);
    }

    private static Relation relation(Relation.Kind kind, int from, int to) {
        return new Relation(kind, id(from), id(to), kind.holdsOther() ? Multiplicity.ONE : null);
    }

    private static ClassId id(int number) {
        return new ClassId("c" + number);
    }
}
