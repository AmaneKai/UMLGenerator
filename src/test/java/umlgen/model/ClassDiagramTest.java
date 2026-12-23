package umlgen.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class ClassDiagramTest {
    private static final ClassModel A = emptyClass("A");
    private static final ClassModel B = emptyClass("B");
    private static final Relation A_USES_B =
            new Relation(Relation.Kind.DEPENDENCY, A.id(), B.id(), null);

    @Test
    void relationsNeedBothClasses() {
        assertDoesNotThrow(() -> new ClassDiagram(List.of(A, B), List.of(A_USES_B)));
        assertThrows(IllegalArgumentException.class,
                () -> new ClassDiagram(List.of(A), List.of(A_USES_B)));
    }

    @Test
    void classesAppearOnce() {
        assertThrows(IllegalArgumentException.class,
                () -> new ClassDiagram(List.of(A, A), List.of()));
    }

    @Test
    void idsAreNotBlank() {
        assertThrows(IllegalArgumentException.class, () -> new ClassId(" "));
    }

    private static ClassModel emptyClass(String name) {
        return new ClassModel(new ClassId(name), name, null, false, List.of(), List.of());
    }
}
