package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import umlgen.model.*;

/** A filled diamond needs a new object that is seen to go into the field. */
class KeptObjectsTest {
    static class Item {
        String name = "";
    }

    static class SpecialItem extends Item {}

    // Made and kept here

    static class AddsNew {
        final List<Item> items = new ArrayList<>();

        void add(String name) {
            Item item = new Item();
            item.name = name;
            items.add(item);
        }
    }

    static class AddsSubclass {
        final List<Item> items = new ArrayList<>();

        void add() {
            items.add(new SpecialItem());
        }
    }

    static class StartsFull {
        final List<Item> items = new ArrayList<>(List.of(new Item(), new Item()));
    }

    static class FillsArray {
        final Item[] items = new Item[2];

        FillsArray() {
            for (int i = 0; i < items.length; i++) items[i] = new Item();
        }
    }

    static class FillsLocalList {
        final List<Item> items;

        FillsLocalList() {
            List<Item> filled = new ArrayList<>();
            filled.add(new Item());
            items = filled;
        }
    }

    static class UsesOwnMethods {
        private final List<Item> items = new ArrayList<>();

        void add(long unused) {
            keep(unused, make());
        }

        private Item make() {
            return new Item();
        }

        private void keep(long unused, Item item) {
            getItems().add(item);
        }

        List<Item> getItems() {
            return items;
        }
    }

    static class AddsInLambda {
        final List<Item> items = new ArrayList<>();

        void add(List<String> names) {
            names.forEach(name -> items.add(new Item()));
        }
    }

    static class CollectsStream {
        final List<Item> items;

        CollectsStream(List<String> names) {
            items = names.stream().map(name -> new Item()).collect(Collectors.toList());
        }
    }

    static class AddsFromStream {
        final List<Item> items = new ArrayList<>();

        void add(int count) {
            Stream.generate(Item::new).limit(count).forEach(items::add);
        }
    }

    static class GroupsInMap {
        final Map<String, List<Item>> items = new HashMap<>();

        void add(String key) {
            items.computeIfAbsent(key, unused -> new ArrayList<>()).add(new Item());
        }
    }

    static class MapsToNew {
        final Map<String, Item> items = new HashMap<>();

        Item get(String key) {
            return items.computeIfAbsent(key, unused -> new Item());
        }
    }

    static class AddsInsideMap {
        final Map<String, List<Item>> items = new HashMap<>();

        void addToAll() {
            items.values().forEach(list -> list.add(new Item()));
        }
    }

    // Not seen to be both made and kept here

    static class AddsGiven {
        final List<Item> items = new ArrayList<>();

        void add(Item item) {
            items.add(item);
        }
    }

    static class MakesForSomethingElse {
        final List<Item> items = new ArrayList<>();

        boolean hasEmpty() {
            Item empty = new Item();
            return items.contains(empty) || items.indexOf(new Item()) > 0;
        }

        void add(Item item) {
            items.add(item);
        }
    }

    static class ReturnsDefault {
        final Map<String, Item> items = new HashMap<>();

        Item get(String key) {
            return items.getOrDefault(key, new Item());
        }
    }

    static class AddsToCopy {
        final List<Item> items = new ArrayList<>();

        List<Item> withOneMore() {
            List<Item> copy = new ArrayList<>(items);
            copy.add(new Item());
            List<Item> another = items.stream().collect(Collectors.toList());
            another.add(new Item());
            return copy;
        }
    }

    @ParameterizedTest
    @ValueSource(classes = {AddsNew.class, AddsSubclass.class, StartsFull.class, FillsArray.class,
            FillsLocalList.class, UsesOwnMethods.class, AddsInLambda.class, CollectsStream.class,
            AddsFromStream.class, GroupsInMap.class, MapsToNew.class,
            AddsInsideMap.class})
    void isCompositionWhenNewObjectsAreKept(Class<?> holder) {
        assertEquals(Relation.Kind.COMPOSITION, kindOfItems(holder));
    }

    @ParameterizedTest
    @ValueSource(classes = {AddsGiven.class, MakesForSomethingElse.class, ReturnsDefault.class,
            AddsToCopy.class})
    void isAggregationOtherwise(Class<?> holder) {
        assertEquals(Relation.Kind.AGGREGATION, kindOfItems(holder));
    }

    static class FluentItem extends Item {
        FluentItem withName(String name) {
            this.name = name;
            return this;
        }
    }

    static class KeepsFluent {
        final List<Item> items = new ArrayList<>();

        void add(String name) {
            items.add(new FluentItem().withName(name));
        }
    }

    static class MutatesClonedArray {
        final List<Item> items = new ArrayList<>();

        Item[] withExtra() {
            Item[] copy = items.toArray(new Item[1]);
            copy[0] = new Item();
            return copy;
        }
    }

    @Test
    void fluentReturnThisPreservesComposition() {
        Set<Class<?>> known = Set.of(KeepsFluent.class, Item.class, FluentItem.class);
        KeptObjects kept = new KeptObjects(known);
        assertTrue(kept.areMadeFor(KeepsFluent.class, "items", Item.class));
    }

    @Test
    void mutatingToArrayCopyIsNotComposition() {
        assertEquals(Relation.Kind.AGGREGATION, kindOfItems(MutatesClonedArray.class));
    }

    /** Keeps new items in one list, and given ones in another. */
    static class HasTwoLists {
        final List<Item> made = new ArrayList<>(List.of(new Item()));
        final List<Item> given = new ArrayList<>();
    }

    @Test
    void looksAtEachFieldOnItsOwn() {
        KeptObjects kept = new KeptObjects(Set.of(HasTwoLists.class, Item.class));
        assertTrue(kept.areMadeFor(HasTwoLists.class, "made", Item.class));
        assertFalse(kept.areMadeFor(HasTwoLists.class, "given", Item.class));
    }

    private static Relation.Kind kindOfItems(Class<?> holder) {
        Set<Class<?>> known = Set.of(holder, Item.class, SpecialItem.class);
        return RelationFinder.find(holder, known, new KeptObjects(known)).stream()
                .filter(relation -> relation.to().equals(ClassId.of(Item.class)))
                .map(Relation::kind).findFirst().orElseThrow();
    }
}
