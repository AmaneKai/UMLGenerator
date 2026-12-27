package umlgen.model;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.*;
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
        assertThrows(IllegalArgumentException.class,
                () -> new ClassDiagram(List.of(B), List.of(A_USES_B)));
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

    @Test
    void idsAllowKotlinNamesWithSpacesAndRejectPrimitivesOrArrays() {
        assertDoesNotThrow(() -> new ClassId("app.MainKt$load data$1"));
        assertThrows(IllegalArgumentException.class, () -> ClassId.of(int.class));
        assertThrows(IllegalArgumentException.class, () -> ClassId.of(String[].class));
    }

    @Test
    void withoutMethodsDropsOperationsOnly() {
        ClassModel.Member field = new ClassModel.Member(Visibility.PRIVATE, false, false, true,
                "id: int");
        ClassModel.Member op = new ClassModel.Member(Visibility.PUBLIC, false, false, false,
                "run(): void");
        ClassModel model = new ClassModel(new ClassId("A"), "A", null, false,
                List.of(field), List.of(op));
        ClassDiagram stripped = new ClassDiagram(List.of(model), List.of()).withoutMethods();

        assertEquals(List.of(field), stripped.classes().get(0).fields());
        assertEquals(List.of(), stripped.classes().get(0).operations());
    }

    @Test
    void validatesClassModelAndMemberInvariants() {
        assertThrows(IllegalArgumentException.class,
                () -> new ClassModel(A.id(), " ", null, false, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ClassModel(A.id(), "A", Stereotype.INTERFACE, true, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ClassModel.Member(Visibility.PUBLIC, false, false, false, " "));
        assertThrows(IllegalArgumentException.class,
                () -> new ClassModel.Member(Visibility.PUBLIC, true, true, false, "m(): void"));
        assertThrows(IllegalArgumentException.class,
                () -> new ClassModel.Member(Visibility.PUBLIC, false, true, true, "m(): void"));
        assertThrows(IllegalArgumentException.class,
                () -> new ClassModel.Member(Visibility.PRIVATE, false, true, false, "m(): void"));
    }

    @Test
    void formatsStereotypeAndVisibilitySafelyAcrossLocales() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("interface", Stereotype.INTERFACE.toString());
        } finally {
            Locale.setDefault(previous);
        }
        assertEquals("+", Visibility.of(Modifier.PUBLIC).toString());
        assertEquals("#", Visibility.of(Modifier.PROTECTED).toString());
        assertEquals("-", Visibility.of(Modifier.PRIVATE).toString());
        assertEquals("~", Visibility.of(0).toString());
    }

    private static ClassModel emptyClass(String name) {
        return new ClassModel(new ClassId(name), name, null, false, List.of(), List.of());
    }
}
