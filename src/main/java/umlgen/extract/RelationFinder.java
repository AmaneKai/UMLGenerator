package umlgen.extract;

import java.lang.reflect.*;
import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.model.*;

/** Finds how one class is related to others. */
@UtilityClass
class RelationFinder {
    /** Only finds relations to the known classes. */
    static List<Relation> find(Class<?> source, Set<Class<?>> known) {
        BytecodeReferences.References references = BytecodeReferences.of(source);
        List<Relation> relations = new ArrayList<>(parents(source, known));
        relations.addAll(held(source, known, references.created()));

        // A stronger relationship already implies the class is used.
        Set<ClassId> related = relations.stream().map(Relation::to).collect(Collectors.toSet());
        related.add(ClassId.of(source));
        known.stream().map(ClassId::of).sorted()
                .filter(id -> references.mentioned().contains(id) && !related.contains(id))
                .map(id -> new Relation(Relation.Kind.DEPENDENCY, ClassId.of(source), id, null))
                .forEach(relations::add);
        return relations;
    }

    private static List<Relation> parents(Class<?> source, Set<Class<?>> known) {
        List<Relation> relations = new ArrayList<>();
        Class<?> parent = source.getSuperclass();
        if (parent != null && known.contains(parent)) {
            relations.add(new Relation(Relation.Kind.INHERITANCE, ClassId.of(source),
                    ClassId.of(parent), null));
        }
        Relation.Kind kind = source.isInterface() ? Relation.Kind.INHERITANCE
                : Relation.Kind.IMPLEMENTATION;
        for (Class<?> implemented : source.getInterfaces()) {
            if (!known.contains(implemented))
                continue;

            relations.add(new Relation(kind, ClassId.of(source), ClassId.of(implemented), null));
        }

        return relations;
    }

    /** Fields of the same type and multiplicity share one relation. */
    private static List<Relation> held(Class<?> source, Set<Class<?>> known, Set<ClassId> created) {
        Map<Class<?>, Set<Multiplicity>> held = new LinkedHashMap<>();
        for (Field field : source.getDeclaredFields()) {
            if (field.isSynthetic() || field.isEnumConstant())
                continue;

            Map<Class<?>, Multiplicity> targets = new LinkedHashMap<>();
            collectTargets(field.getGenericType(), Multiplicity.ONE, known, targets);
            targets.forEach((target, multiplicity) -> held
                    .computeIfAbsent(target, key -> EnumSet.noneOf(Multiplicity.class))
                    .add(multiplicity));
        }

        List<Relation> relations = new ArrayList<>();
        held.forEach((target, multiplicities) -> {
            boolean isCreated = created.contains(ClassId.of(target));
            multiplicities.forEach(multiplicity -> relations.add(
                    new Relation(kind(multiplicity, isCreated), ClassId.of(source),
                            ClassId.of(target), multiplicity)));
        });

        return relations;
    }

    private static Relation.Kind kind(Multiplicity multiplicity, boolean isCreated) {
        if (multiplicity != Multiplicity.MANY)
            return Relation.Kind.ASSOCIATION;

        return isCreated ? Relation.Kind.COMPOSITION : Relation.Kind.AGGREGATION;
    }

    /** Finds the known classes a type mentions, so that {@code List<Order>} leads to Order. */
    private static void collectTargets(Type type, Multiplicity multiplicity, Set<Class<?>> known,
                                       Map<Class<?>, Multiplicity> targets) {
        if (type instanceof Class<?> plain && plain.isArray()) {
            collectTargets(plain.getComponentType(), Multiplicity.MANY, known, targets);
        } else if (type instanceof Class<?> plain && known.contains(plain)) {
            targets.putIfAbsent(plain, multiplicity);
        } else if (type instanceof GenericArrayType array) {
            collectTargets(array.getGenericComponentType(), Multiplicity.MANY, known, targets);
        } else if (type instanceof WildcardType wildcard) {
            for (Type bound : wildcard.getLowerBounds()) {
                collectTargets(bound, multiplicity, known, targets);
            }
            for (Type bound : wildcard.getUpperBounds()) {
                collectTargets(bound, multiplicity, known, targets);
            }
        } else if (type instanceof ParameterizedType generic) {
            Class<?> container = (Class<?>) generic.getRawType();
            collectTargets(container, multiplicity, known, targets);
            Multiplicity inside = multiplicityInside(container, multiplicity);
            for (Type argument : generic.getActualTypeArguments()) {
                collectTargets(argument, inside, known, targets);
            }
        }
    }


    private static void collectTargets(Type type, Multiplicity multiplicity, Set<Class<?>> known,
                                   Map<Class<?>, Multiplicity> targets) {
        switch (type) {
            case Class<?> plain when plain.isArray() ->
                collectTargets(plain.getComponentType(), Multiplicity.MANY, known, targets);
            case Class<?> plain when known.contains(plain) ->
                targets.putIfAbsent(plain, multiplicity);
            case GenericArrayType array ->
                collectTargets(array.getGenericComponentType(), Multiplicity.MANY, known, targets);
            case WildcardType wildcard -> {
                for (Type bound : wildcard.getLowerBounds()) {
                    collectTargets(bound, multiplicity, known, targets);
                }
                for (Type bound : wildcard.getUpperBounds()) {
                    collectTargets(bound, multiplicity, known, targets);
                }
            }
            case ParameterizedType generic -> {
                Class<?> container = (Class<?>) generic.getRawType();
                collectTargets(container, multiplicity, known, targets);
                Multiplicity inside = multiplicityInside(container, multiplicity);
                for (Type arg : generic.getActualTypeArguments()) {
                    collectTargets(arg, inside, known, targets);
                }
            }
            default -> {}
        }
    }

    private static Multiplicity multiplicityInside(Class<?> container, Multiplicity outside) {
        boolean holdsMany = Iterable.class.isAssignableFrom(container)
                || Map.class.isAssignableFrom(container);
        if (holdsMany)
            return Multiplicity.MANY;

        boolean isOptional = container == Optional.class && outside == Multiplicity.ONE;
        return isOptional ? Multiplicity.OPTIONAL : outside;
    }
}
