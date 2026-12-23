package umlgen.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

class RelationTest {
    private static final ClassId A = new ClassId("A");
    private static final ClassId B = new ClassId("B");

    @ParameterizedTest
    @EnumSource(names = {"INHERITANCE", "IMPLEMENTATION", "DEPENDENCY"})
    void onlyHeldClassesHaveAMultiplicity(Relation.Kind kind) {
        assertDoesNotThrow(() -> new Relation(kind, A, B, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Relation(kind, A, B, Multiplicity.MANY));
    }

    @ParameterizedTest
    @EnumSource(names = {"ASSOCIATION", "AGGREGATION", "COMPOSITION"})
    void heldClassesNeedAMultiplicity(Relation.Kind kind) {
        assertDoesNotThrow(() -> new Relation(kind, A, B, Multiplicity.MANY));
        assertThrows(IllegalArgumentException.class, () -> new Relation(kind, A, B, null));
    }
}
