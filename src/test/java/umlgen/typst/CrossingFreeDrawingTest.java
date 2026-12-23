package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.model.*;

class CrossingFreeDrawingTest {
    private static final int INTERFACES = 5;
    private static final int CLASSES = 8;
    /** Leaves out some lines, so that not all classes have the same ones. */
    private static final int SKIPPED = 3;

    /** Only inheritance, and too much of it, so some of that has to be written. */
    @Test
    void relatedClassesStayConnectedWhenInheritanceDoesNotFit() {
        List<Relation> relations = new ArrayList<>();
        for (int child = 0; child < CLASSES; child++) {
            for (int parent = 0; parent < INTERFACES; parent++) {
                if ((child + parent) % SKIPPED != 0)
                    relations.add(new Relation(Relation.Kind.IMPLEMENTATION,
                            new ClassId("Class" + child), new ClassId("Interface" + parent), null));
            }
        }
        List<ClassModel> classes = relations.stream()
                .flatMap(relation -> List.of(relation.from(), relation.to()).stream())
                .distinct()
                .map(id -> new ClassModel(id, id.value(), null, false, List.of(), List.of()))
                .toList();

        Drawing drawing = CrossingFreeDrawing.of(new ClassDiagram(classes, relations));

        assertTrue(drawing.drawn().size() < relations.size(), "everything fits, so nothing tested");
        assertEquals(CLASSES + INTERFACES, connectedToFirst(drawing.drawn()).size());
    }

    private static Set<ClassId> connectedToFirst(List<Relation> lines) {
        Set<ClassId> found = new HashSet<>(Set.of(lines.get(0).from()));
        boolean hasGrown = true;
        while (hasGrown) {
            hasGrown = false;
            for (Relation line : lines) {
                if (found.contains(line.from()) || found.contains(line.to()))
                    hasGrown |= found.addAll(List.of(line.from(), line.to()));
            }
        }
        return found;
    }
}
