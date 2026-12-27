package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.model.*;
import umlgen.model.ClassModel.*;

class ClassContentsTest {
    static class Chain<T> {
        class Node {
            Node next;
        }
    }

    static class Built {
        Built(String name) {}

        Built() {}

        Built(int first, int second) {}

        Built(int first) {}
    }

    record WithOverload(int value) {
        String toString(String prefix) {
            return prefix + value;
        }
    }

    interface Basket<T> extends Iterable<T> {}

    static class OuterGeneric<T> {
        class InnerList extends ArrayList<String> {}

        InnerList items() {
            return new InnerList();
        }
    }

    static class Thing {}

    static class Pair<A, B> {
        A first;
        B second;
    }

    static class MixedHolder<T extends List<Thing>> {
        Basket<Thing> basket;
        OuterGeneric<Thing> outer;
        Pair<Thing, List<Thing>> both;
        T bounded;
    }

    static class OuterShop {
        static class Shelf<T> {}
    }

    static class HasShelf {
        OuterShop.Shelf<Thing> shelf;
    }

    record EntityId<E>(UUID value) implements Comparable<EntityId<E>> {
        @Override
        public int compareTo(EntityId<E> other) {
            return value.compareTo(other.value);
        }
    }

    static class HasEntityId {
        EntityId<Thing> id;
    }

    @Test
    void innerClassesOfGenericClassesKeepTheirName() {
        assertEquals(List.of("next: Node"),
                texts(ModelExtractor.model(Chain.Node.class).fields()));
    }

    @Test
    void constructorsAreInSourceOrder() {
        List<Integer> counts = texts(ModelExtractor.model(Built.class).operations()).stream()
                .map(text -> text.equals("Built()") ? 0 : text.split(",").length).toList();
        assertEquals(List.of(1, 0, 2, 1), counts);
    }

    @Test
    void keepsOverloadedRecordMethods() {
        List<String> operations = texts(ModelExtractor.model(WithOverload.class).operations());
        assertTrue(operations.stream().anyMatch(text -> text.startsWith("toString(prefix: String)")),
                "overloaded toString should be kept: " + operations);
    }

    @Test
    void handlesProjectGenericInterfacesInnerIterablesAndMixedMultiplicities() {
        Set<Class<?>> known = Set.of(MixedHolder.class, Basket.class, OuterGeneric.class,
                Pair.class, Thing.class);
        List<Relation> relations = RelationFinder.find(MixedHolder.class, known,
                new KeptObjects(known));
        List<Multiplicity> thingMultiplicities = relations.stream()
                .filter(relation -> relation.to().equals(ClassId.of(Thing.class)))
                .map(Relation::multiplicity)
                .toList();
        assertTrue(thingMultiplicities.contains(Multiplicity.ONE));
        assertTrue(thingMultiplicities.contains(Multiplicity.MANY));
    }

    @Test
    void enclosingClassOfNestedGenericTypeIsNotATarget() {
        Set<Class<?>> shopKnown = Set.of(HasShelf.class, OuterShop.class,
                OuterShop.Shelf.class, Thing.class);
        List<Relation> shopRelations = RelationFinder.find(HasShelf.class, shopKnown,
                new KeptObjects(shopKnown));
        assertFalse(shopRelations.stream()
                .anyMatch(r -> r.to().equals(ClassId.of(OuterShop.class))),
                "enclosing class OuterShop must not be a target: " + shopRelations);

        Set<Class<?>> chainKnown = Set.of(Chain.class, Chain.Node.class);
        List<Relation> nodeRelations = RelationFinder.find(Chain.Node.class, chainKnown,
                new KeptObjects(chainKnown));
        assertFalse(nodeRelations.stream()
                .anyMatch(r -> r.to().equals(ClassId.of(Chain.class)) && r.kind().holdsOther()),
                "enclosing class Chain must not be held by Node: " + nodeRelations);
    }

    @Test
    void comparableIdDoesNotHoldItsTypeArgument() {
        Set<Class<?>> known = Set.of(HasEntityId.class, EntityId.class, Thing.class);
        List<Relation> relations = RelationFinder.find(HasEntityId.class, known,
                new KeptObjects(known));
        assertTrue(relations.stream()
                .anyMatch(r -> r.to().equals(ClassId.of(EntityId.class)) && r.kind().holdsOther()));
        assertFalse(relations.stream()
                .anyMatch(r -> r.to().equals(ClassId.of(Thing.class)) && r.kind().holdsOther()),
                "EntityId implements Comparable<EntityId<E>>, it does not hold E: " + relations);
    }

    private static List<String> texts(List<Member> members) {
        return members.stream().map(Member::text).toList();
    }
}
