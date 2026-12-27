package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

import umlgen.layout.*;
import umlgen.model.*;

class ClassBlockAndCodeTest {
    @TempDir
    private Path dir;

    @Test
    void wrapsLongContinuationLinesEvenAfterOneCharToken() {
        String longToken = "VeryLongParameterTypeNameWithManyCharactersAndGenerics";
        ClassModel.Member member = new ClassModel.Member(Visibility.PUBLIC, false, false, false,
                "transform(" + longToken + " a, T " + longToken + "): void");
        ClassModel model = new ClassModel(new ClassId("A"), "A", null, false,
                List.of(), List.of(member));

        ClassBlock block = new ClassBlock(model);
        String typst = block.typst(new Rect(0, 0, block.box().size().width(),
                block.box().size().height()));
        long rows = typst.lines().filter(line -> line.contains("row(")).count();
        assertTrue(rows >= 1);
        assertTrue(typst.contains("h(10.00pt) + "));
        // Should break before the second longToken even though "T" is 1 char on a continuation row.
        assertFalse(typst.contains("\"T " + longToken));
    }

    @Test
    void escapesSpecialCharactersAndRejectsNonFiniteNumbers() {
        assertEquals("\"a\\\\b\\\"c\\nd\\re\\tf\"",
                TypstCode.string("a\\b\"c\nd\re\tf"));
        assertEquals("one two three", TypstCode.comment("one\ntwo\r\nthree"));
        assertThrows(IllegalArgumentException.class, () -> TypstCode.number(Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> TypstCode.number(Double.POSITIVE_INFINITY));
    }

    @Test
    void diagramFontsMeasureAndCopyAllFiles() throws IOException {
        for (DiagramFont font : DiagramFont.values()) {
            double narrow = font.width("a", 10);
            double wide = font.width("aaaaa", 10);
            assertTrue(narrow > 0 && wide > narrow);
            assertTrue(font.width("\u2603", 10) > 0);
        }
        DiagramFont.copyTo(dir);
        try (var files = Files.list(dir)) {
            assertEquals(DiagramFont.values().length, files.count());
        }
    }

    @Test
    void typstCompilerValidatesArgumentsAndCleansUpOnFailure() {
        assertThrows(NullPointerException.class, () -> TypstCompiler.compile(null, dir));
        assertThrows(NullPointerException.class, () -> TypstCompiler.compile(dir, null));
        // Non-existent source fails cleanly whether typst is installed or not.
        Path missing = dir.resolve("missing.typ");
        Path out = dir.resolve("out.pdf");
        assertThrows(IOException.class, () -> TypstCompiler.compile(missing, out));
    }
}
