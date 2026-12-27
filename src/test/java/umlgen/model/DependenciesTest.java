package umlgen.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class DependenciesTest {
    private static final ClassId A = new ClassId("A");
    private static final ClassId B = new ClassId("B");
    private static final ClassId C = new ClassId("C");
    private static final Relation A_USES_B = uses(A, B);
    private static final Relation A_USES_C = uses(A, C);
    private static final Relation B_HAS_C =
            new Relation(Relation.Kind.ASSOCIATION, B, C, Multiplicity.ONE);
    private static final Relation B_USES_A = uses(B, A);

    @Test
    void keyLeavesOutImpliedArrows() {
        List<Relation> all = List.of(A_USES_C, A_USES_B, B_HAS_C);
        assertEquals(Set.of(A_USES_B, B_HAS_C), Set.copyOf(Dependencies.KEY.filter(all)));
        assertEquals(all, Dependencies.ALL.filter(all));
        assertEquals(List.of(B_HAS_C), Dependencies.NONE.filter(all));
    }

    @Test
    void keyPreservesRelationOrder() {
        List<Relation> all = List.of(A_USES_C, A_USES_B, B_HAS_C);
        assertEquals(List.of(A_USES_B, B_HAS_C), Dependencies.KEY.filter(all));
    }

    @Test
    void keyKeepsBothDirectionsOfACycle() {
        List<Relation> cycle = List.of(A_USES_B, B_USES_A);
        assertEquals(Set.copyOf(cycle), Set.copyOf(Dependencies.KEY.filter(cycle)));
    }

    @Test
    void keyKeepsSelfDependencyWhenNoOtherPathExists() {
        Relation self = uses(A, A);
        assertEquals(List.of(self), Dependencies.KEY.filter(List.of(self)));
        assertEquals(List.of(A_USES_B, B_USES_A),
                Dependencies.KEY.filter(List.of(self, A_USES_B, B_USES_A)));
    }

    @Test
    void returnsUnmodifiableListsAndRejectsNullElements() {
        List<Relation> withNull = Arrays.asList(A_USES_B, null);
        for (Dependencies mode : Dependencies.values()) {
            assertThrows(NullPointerException.class, () -> mode.filter(withNull));
            assertThrows(UnsupportedOperationException.class,
                    () -> mode.filter(List.of(B_HAS_C)).add(A_USES_B));
        }
    }

    private static Relation uses(ClassId from, ClassId to) {
        return new Relation(Relation.Kind.DEPENDENCY, from, to, null);
    }
}
