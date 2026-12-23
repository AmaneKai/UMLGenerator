package umlgen.typst;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.layout.*;
import umlgen.model.*;

class LinePrioritiesTest {
    @Test
    void inheritanceAndConnectionsComeFirst() {
        List<Relation> relations = List.of(
                relation(Relation.Kind.DEPENDENCY, "Plant", "Entity"),
                relation(Relation.Kind.ASSOCIATION, "Plant", "Living"),
                relation(Relation.Kind.INHERITANCE, "Plant", "Entity"),
                relation(Relation.Kind.INHERITANCE, "Entity", "Living"),
                // Not needed to connect the classes, but still inheritance
                relation(Relation.Kind.IMPLEMENTATION, "Plant", "Living"),
                relation(Relation.Kind.DEPENDENCY, "Game", "Plant"));

        assertEquals(List.of(LinePriority.OPTIONAL, LinePriority.IMPORTANT, LinePriority.ESSENTIAL,
                LinePriority.ESSENTIAL, LinePriority.MAJOR, LinePriority.ESSENTIAL),
                LinePriorities.of(relations));
    }

    @Test
    void onlyLinesThatConnectNothingNewAreSpare() {
        List<Relation> relations = List.of(
                relation(Relation.Kind.ASSOCIATION, "Shop", "Order"),
                relation(Relation.Kind.ASSOCIATION, "Order", "Item"),
                relation(Relation.Kind.DEPENDENCY, "Shop", "Item"),
                relation(Relation.Kind.INHERITANCE, "Book", "Item"));

        // Without the first and third line nothing leads to the shop, so the first one stays.
        assertEquals(List.of(2), LinePriorities.spare(relations, List.of(0, 2)));
        assertEquals(List.of(), LinePriorities.spare(relations, List.of(3)));
    }

    private static Relation relation(Relation.Kind kind, String from, String to) {
        return new Relation(kind, new ClassId(from), new ClassId(to),
                kind.holdsOther() ? Multiplicity.ONE : null);
    }
}
