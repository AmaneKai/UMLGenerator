package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;

import umlgen.*;
import umlgen.extract.*;
import umlgen.model.*;

/** Draws this project itself, which is too large to fit without small copies of classes. */
class WholeProjectTest {
    @Test
    void everyRelationshipOfAProjectIsAnArrow() throws Exception {
        ClassDiagram diagram = thisProject();

        String typst = TypstFormatter.format(diagram, Theme.LIGHT);

        RelationText texts = new RelationText(diagram.classes());
        assertEquals(count(diagram.relations().stream().map(texts::sentence)),
                count(arrows(typst.lines().toList())));
        assertTrue(typst.contains("\n#copy("), "everything fits, so nothing was tested");
    }

    private static ClassDiagram thisProject() throws Exception {
        URI classes = Main.class.getProtectionDomain().getCodeSource().getLocation().toURI();
        List<Path> libraries = Stream.of(System.getProperty("java.class.path")
                .split(System.getProperty("path.separator"))).map(Path::of).toList();
        SkippedClasses skipped = new SkippedClasses();
        ClassDiagram diagram = ModelExtractor.extract(ClassResolver.resolve(
                List.of(Path.of(classes)), libraries, name -> true, skipped), skipped);
        assertEquals(List.of(), List.copyOf(skipped.warnings()));
        return diagram.showing(Dependencies.KEY);
    }

    /** What the comment above each line says. A comment without a line does not count. */
    private static Stream<String> arrows(List<String> lines) {
        return IntStream.range(1, lines.size())
                .filter(i -> lines.get(i).startsWith("#edge(")
                        && lines.get(i).contains("curve.line("))
                .mapToObj(i -> lines.get(i - 1).substring("// ".length()));
    }

    private static Map<String, Long> count(Stream<String> sentences) {
        return sentences.collect(Collectors.groupingBy(Function.identity(), TreeMap::new,
                Collectors.counting()));
    }
}
