package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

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
        SkippedClasses skipped = new SkippedClasses();
        diagram = ModelExtractor.extract(ClassResolver.resolve(List.of(classes), List.of(),
                name -> name.startsWith(SHOP + "."), skipped), skipped);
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
        "FillsObservable, COMPOSITION",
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

    @Test
    void whatAnonymousClassesUseCountsForTheClassAroundThem() {
        ClassId user = new ClassId(SHOP + ".StartsInAnonymous");
        assertTrue(diagram.relations().contains(new Relation(Relation.Kind.DEPENDENCY, user,
                ClassId.of(Shelf.class), null)));
    }

    @Test
    void anOptionOfALibraryHoldsAtMostOne() {
        ClassId holder = new ClassId(SHOP + ".HasOption");
        assertTrue(diagram.relations().contains(new Relation(Relation.Kind.ASSOCIATION, holder,
                ClassId.of(Part.class), Multiplicity.OPTIONAL)));
    }

    @ParameterizedTest
    @CsvSource({
        // Copies of database rows, and constants
        "LoadsRows, AGGREGATION Row",
        "HasColor, ASSOCIATION Color ASSOCIATION HasColor$Size",
        // Tag only holds the part
        "HasTag, ASSOCIATION Part ASSOCIATION Tag",
        "HasRack, AGGREGATION Part ASSOCIATION Rack",
        "LocalList, DEPENDENCY Part",
        "HasBound, AGGREGATION Part ASSOCIATION Part",
        "HasSwing, AGGREGATION Part",
        "InheritsPart, INHERITANCE HiddenBase",
        "UsesConstant, DEPENDENCY Limits",
        // Allowing a subclass is not using it
        "Closed, ''"})
    void hasTheseRelations(String holder, String expected) {
        ClassId from = new ClassId(SHOP + "." + holder);
        String found = diagram.relations().stream()
                .filter(relation -> relation.from().equals(from))
                .map(relation -> relation.kind() + " "
                        + relation.to().value().substring(SHOP.length() + 1))
                .sorted().collect(Collectors.joining(" "));
        assertEquals(expected, found);
    }
}
