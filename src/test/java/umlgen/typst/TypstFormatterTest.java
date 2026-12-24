package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.extract.*;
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
    void everyLineSaysWhichClassesItConnects() {
        List<String> lines = format(Theme.LIGHT).lines().toList();

        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("#edge("))
                assertTrue(lines.get(i - 1).startsWith("// "), "nothing above " + lines.get(i));
        }
        int comment = lines.indexOf("// Account<T extends Comparable<T>> owns 0..* Transaction");
        assertTrue(comment >= 0, "no comment for the transactions");
        assertTrue(lines.get(comment + 2).startsWith("#shape(fill: ink, "));
    }

    private static String format(Theme theme) {
        ClassDiagram diagram = ModelExtractor.extract(
                List.of(Account.class, Customer.class, Transaction.class), new SkippedClasses());
        return TypstFormatter.format(diagram, theme);
    }

    private static String withoutShades(String typst) {
        return typst.replaceAll("(?m)^#let (paper|box-fill|ink|divider) = .*$", "");
    }
}
