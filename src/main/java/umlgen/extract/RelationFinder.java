package umlgen.extract;

import java.lang.reflect.*;
import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.model.*;

/** Finds how one class is related to others. */
@UtilityClass
class RelationFinder {
    private static final Set<String> ONLY_ABOUT = Set.of("java.lang.Class",
            "java.util.Comparator", "javafx.scene.control.TableColumn");

    /** Hold one object or none, even though some of them can also be looped over. */
    private static final Set<String> AT_MOST_ONE = Set.of("java.util.Optional",
            "com.google.common.base.Optional", "io.vavr.control.Option", "io.vavr.control.Try",
            "io.vavr.control.Either", "io.vavr.control.Validation");

    /** Only finds relations to the known classes. */
    static List<Relation> find(Class<?> source, Set<Class<?>> known, KeptObjects kept) {
        Set<ClassId> knownIds = known.stream().map(ClassId::of).collect(Collectors.toSet());
        return find(source, known, knownIds, kept, BytecodeReferences.of(source));
    }

    static List<Relation> find(Class<?> source, Set<Class<?>> known, Set<ClassId> knownIds,
                               KeptObjects kept, BytecodeReferences.References references) {
        List<Relation> relations = new ArrayList<>(parents(source, known));
        relations.addAll(held(source, known, kept));

        // A stronger relationship already implies the class is used.
        Set<ClassId> related = relations.stream().map(Relation::to).collect(Collectors.toSet());
        related.add(ClassId.of(source));
        references.mentioned().stream()
                .filter(id -> knownIds.contains(id) && !related.contains(id))
                .sorted()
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
    private static List<Relation> held(Class<?> source, Set<Class<?>> known,
                                       KeptObjects kept) {
        // For each class and multiplicity, whether the objects are also made here.
        Map<Class<?>, Map<Multiplicity, Boolean>> held = new LinkedHashMap<>();
        for (Field field : source.getDeclaredFields()) {
            if (field.isSynthetic() || field.isEnumConstant())
                continue;

            Map<Class<?>, Set<Multiplicity>> targets = new LinkedHashMap<>();
            collectTargets(field.getGenericType(), Multiplicity.ONE, known, targets,
                    new HashSet<>());
            targets.forEach((target, multiplicities) -> multiplicities.forEach(multiplicity -> held
                    .computeIfAbsent(target, key -> new EnumMap<>(Multiplicity.class))
                    .merge(multiplicity, isMadeFor(field, target, multiplicity, kept),
                            Boolean::logicalOr)));
        }

        List<Relation> relations = new ArrayList<>();
        held.forEach((target, multiplicities) -> multiplicities.forEach((multiplicity, isMade) ->
                relations.add(new Relation(kind(multiplicity, isMade), ClassId.of(source),
                        ClassId.of(target), multiplicity))));
        return relations;
    }

    private static boolean isMadeFor(Field field, Class<?> target, Multiplicity multiplicity,
                                     KeptObjects kept) {
        // A single object in a static field, such as a constant, is not part of any other object.
        boolean isShared = Modifier.isStatic(field.getModifiers())
                && multiplicity != Multiplicity.MANY;
        return !isShared && kept.areMadeFor(field.getDeclaringClass(), field.getName(), target);
    }

    private static Relation.Kind kind(Multiplicity multiplicity, boolean isMadeHere) {
        if (isMadeHere)
            return Relation.Kind.COMPOSITION;

        return multiplicity == Multiplicity.MANY ? Relation.Kind.AGGREGATION
                : Relation.Kind.ASSOCIATION;
    }

    /** Finds the known classes a type mentions, so that {@code List<Order>} leads to Order. */
    private static void collectTargets(Type type, Multiplicity multiplicity, Set<Class<?>> known,
                                       Map<Class<?>, Set<Multiplicity>> targets,
                                       Set<TypeVariable<?>> visited) {
        if (type instanceof Class<?> plain && plain.isArray()) {
            collectTargets(plain.getComponentType(), Multiplicity.MANY, known, targets, visited);
        } else if (type instanceof Class<?> plain && known.contains(plain)) {
            targets.computeIfAbsent(plain, ignored -> EnumSet.noneOf(Multiplicity.class))
                    .add(multiplicity);
        } else if (type instanceof GenericArrayType array) {
            collectTargets(array.getGenericComponentType(), Multiplicity.MANY, known, targets,
                    visited);
        } else if (type instanceof TypeVariable<?> variable) {
            if (visited.add(variable)) {
                for (Type bound : variable.getBounds())
                    collectTargets(bound, multiplicity, known, targets, visited);
                visited.remove(variable);
            }
        } else if (type instanceof WildcardType wildcard) {
            for (Type bound : wildcard.getLowerBounds()) {
                collectTargets(bound, multiplicity, known, targets, visited);
            }
            for (Type bound : wildcard.getUpperBounds()) {
                collectTargets(bound, multiplicity, known, targets, visited);
            }
        } else if (type instanceof ParameterizedType generic) {
            Class<?> container = (Class<?>) generic.getRawType();
            collectTargets(container, multiplicity, known, targets, visited);
            Multiplicity inside = multiplicityInside(container, multiplicity);
            Type[] arguments = generic.getActualTypeArguments();
            for (int i = 0; i < arguments.length; i++) {
                boolean isHeld = known.contains(container) ? holds(container, i)
                        : !isOnlyAbout(container);
                if (isHeld)
                    collectTargets(arguments[i], inside, known, targets, visited);
            }
        }
    }

    /** Whether it lists objects without being a collection, such as a table in JavaFX. */
    private static boolean givesMany(Class<?> container) {
        List<TypeVariable<?>> parameters = List.of(container.getTypeParameters());
        try {
            return Arrays.stream(container.getMethods()).anyMatch(method ->
                    isListOf(method.getGenericReturnType(), parameters)
                    || isNumbered(method, parameters));
        } catch (LinkageError | TypeNotPresentException e) {
            return false; // Needs a library that is missing.
        }
    }

    private static boolean isListOf(Type type, List<TypeVariable<?>> parameters) {
        return type instanceof ParameterizedType generic
                && Iterable.class.isAssignableFrom((Class<?>) generic.getRawType())
                && Arrays.stream(generic.getActualTypeArguments()).anyMatch(parameters::contains);
    }

    /** Whether it gives the object at a position, such as {@code getElementAt(int)} in Swing. */
    private static boolean isNumbered(Method method, List<TypeVariable<?>> parameters) {
        return Arrays.equals(method.getParameterTypes(), new Class<?>[]{int.class})
                && parameters.contains(method.getGenericReturnType());
    }

    /** Whether it works with objects of a type without keeping any. */
    private static boolean isOnlyAbout(Class<?> container) {
        return container.getPackageName().equals("java.util.function")
                || ONLY_ABOUT.contains(container.getName());
    }

    /**
     * Whether a class of the project keeps objects of a type parameter. In {@code class Id<E, V>}
     * with a single field {@code V value}, the E only says what the id is for.
     */
    private static boolean holds(Class<?> container, int parameter) {
        TypeVariable<?>[] parameters = container.getTypeParameters();
        if (parameter < 0 || parameter >= parameters.length)
            return false;

        TypeVariable<?> variable = parameters[parameter];
        Stream<Type> supertypes = Stream.concat(
                Stream.ofNullable(container.getGenericSuperclass()),
                Arrays.stream(container.getGenericInterfaces())
                        .filter(RelationFinder::isCollectionInterface));
        Stream<Type> held = Stream.concat(supertypes,
                Arrays.stream(container.getDeclaredFields()).map(Field::getGenericType));
        return held.anyMatch(type -> mentions(type, variable));
    }

    private static boolean isCollectionInterface(Type type) {
        return type instanceof ParameterizedType generic
                && generic.getRawType() instanceof Class<?> raw
                && (Iterable.class.isAssignableFrom(raw) || Map.class.isAssignableFrom(raw));
    }

    private static boolean mentions(Type type, TypeVariable<?> variable) {
        if (type instanceof GenericArrayType array)
            return mentions(array.getGenericComponentType(), variable);
        if (type instanceof WildcardType wildcard) {
            return Stream.of(wildcard.getLowerBounds(), wildcard.getUpperBounds())
                    .flatMap(Arrays::stream).anyMatch(bound -> mentions(bound, variable));
        }
        if (type instanceof ParameterizedType generic) {
            return Arrays.stream(generic.getActualTypeArguments())
                    .anyMatch(argument -> mentions(argument, variable));
        }

        return type.equals(variable);
    }

    private static Multiplicity multiplicityInside(Class<?> container, Multiplicity outside) {
        if (AT_MOST_ONE.contains(container.getName()))
            return outside == Multiplicity.ONE ? Multiplicity.OPTIONAL : outside;

        boolean holdsMany = Iterable.class.isAssignableFrom(container)
                || Map.class.isAssignableFrom(container) || givesMany(container);
        return holdsMany ? Multiplicity.MANY : outside;
    }
}
