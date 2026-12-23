package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import umlgen.extract.shop.*;
import umlgen.model.*;

/** Who makes an object, when several classes have a hand in it. */
class ProjectFlowTest {
    private static final String SHOP = Part.class.getPackageName();
    private static ClassDiagram diagram;

    @BeforeAll
    static void readShop() throws Exception {
        Path classes = Path.of(Part.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
        diagram = ModelExtractor.extract(ClassResolver.resolve(List.of(classes), List.of())
                .stream().filter(found -> found.getPackageName().equals(SHOP)).toList());
    }

    @ParameterizedTest
    @CsvSource({
        // Made by the class, or for it
        "Shelf, COMPOSITION",
        "UsesFactory, COMPOSITION",
        "HasBuilder, COMPOSITION",
        "FilledBySubclass, COMPOSITION",
        "FilledByAnonymous, COMPOSITION",
        "MakesOne, COMPOSITION",
        // Made by someone else, who hands them over or still has them
        "GetsMany, AGGREGATION",
        "BorrowsMany, AGGREGATION",
        "GetsOne, ASSOCIATION",
        "HasConstant, ASSOCIATION"})
    void diamondShowsWhoMakesTheParts(String holder, Relation.Kind expected) {
        ClassId from = new ClassId(SHOP + "." + holder);
        List<Relation.Kind> kinds = diagram.relations().stream()
                .filter(relation -> relation.from().equals(from)
                        && relation.to().equals(ClassId.of(Part.class)))
                .map(Relation::kind).toList();
        assertEquals(List.of(expected), kinds);
    }
}
