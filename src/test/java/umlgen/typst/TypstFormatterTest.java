package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;

import umlgen.extract.*;
import umlgen.layout.*;
import umlgen.model.*;
import umlgen.sample.*;

class TypstFormatterTest {
    @Test
    void darkOnlyChangesTheShades() {
        String light = format(Theme.LIGHT);
        String dark = format(Theme.DARK);
        assertNotEquals(light, dark);
        assertEquals(withoutShades(light), withoutShades(dark));
        assertFalse(dark.contains("white") || dark.contains("black"),
                "a light shade is left in the dark theme");
    }

    @Test
    void noCrossingsKeepsEveryRelationship() {
        // Five classes that all use each other cannot be drawn without a crossing.
        int count = 5;
        List<ClassModel> classes = IntStream.range(0, count)
                .mapToObj(TypstFormatterTest::emptyClass)
                .toList();
        List<Relation> relations = new ArrayList<>();
        for (int from = 0; from < count; from++) {
            for (int to = from + 1; to < count; to++) {
                relations.add(new Relation(Relation.Kind.DEPENDENCY, id(from), id(to), null));
            }
        }

        String typst = TypstFormatter.format(new ClassDiagram(classes, relations),
                LayoutStyle.NO_CROSSINGS, Theme.LIGHT);

        long drawn = typst.lines().filter(line -> line.startsWith("#edge(")).count();
        long written = Pattern.compile("row\\(\"uses C").matcher(typst).results().count();
        assertEquals(relations.size(), drawn + written);
        assertTrue(written > 0, "nothing was written as text");
        assertTrue(drawn >= count - 1, "too few lines to connect all classes: " + drawn);
    }

    private static ClassId id(int number) {
        return new ClassId("c" + number);
    }

    private static ClassModel emptyClass(int number) {
        return new ClassModel(id(number), "C" + number, null, false, List.of(), List.of());
    }

    private static String format(Theme theme) {
        ClassDiagram diagram = ModelExtractor.extract(
                List.of(Account.class, Customer.class, Transaction.class));
        return TypstFormatter.format(diagram, LayoutStyle.AUTO, theme);
    }

    private static String withoutShades(String typst) {
        return typst.replaceAll("(?m)^#let (paper|box-fill|ink|divider) = .*$", "");
    }
}
