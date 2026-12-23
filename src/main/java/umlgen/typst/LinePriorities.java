package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * Decides which relations matter most when not all of them can be drawn. Those that keep related
 * classes connected do, then inheritance, since it is what people look for first.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
class LinePriorities {
    /** For each class, one class that stands for all it is connected to so far. */
    private final Map<ClassId, ClassId> groups = new HashMap<>();

    static List<LinePriority> of(List<Relation> relations) {
        LinePriorities priorities = new LinePriorities();
        LinePriority[] result = new LinePriority[relations.size()];
        // "Use" lines come last, so they only connect classes that nothing else does.
        Comparator<Relation> parentsFirst = Comparator
                .comparing((Relation relation) -> !relation.kind().isToParent())
                .thenComparing(LinePriorities::isUse);
        IntStream.range(0, result.length).boxed()
                .sorted(Comparator.comparing(relations::get, parentsFirst))
                .forEach(number -> result[number] = priorities.next(relations.get(number)));
        return List.of(result);
    }

    /** For each class with a relation, one class that stands for all it is connected to. */
    static Map<ClassId, ClassId> groups(List<Relation> relations) {
        LinePriorities connected = new LinePriorities();
        relations.forEach(connected::connect);
        return connected.groups;
    }

    /**
     * Those of the missing lines that can be left out for good: no inheritance, and the others
     * still connect the same classes without them.
     *
     * @param missing most important first, which are then the first ones to stay
     */
    static List<Integer> spare(List<Relation> relations, List<Integer> missing) {
        LinePriorities connected = new LinePriorities();
        Set<Integer> left = new HashSet<>(missing);
        IntStream.range(0, relations.size()).filter(line -> !left.contains(line))
                .forEach(line -> connected.connect(relations.get(line)));
        // Inheritance stays in any case, so what it connects does not need other lines.
        missing.stream().map(relations::get).filter(relation -> relation.kind().isToParent())
                .forEach(connected::connect);
        return missing.stream().filter(line -> !relations.get(line).kind().isToParent())
                .filter(line -> !connected.connect(relations.get(line))).toList();
    }

    private static boolean isUse(Relation relation) {
        return relation.kind() == Relation.Kind.DEPENDENCY;
    }

    private LinePriority next(Relation relation) {
        if (connect(relation))
            return LinePriority.ESSENTIAL;
        if (relation.kind().isToParent())
            return LinePriority.MAJOR;

        return isUse(relation) ? LinePriority.OPTIONAL : LinePriority.IMPORTANT;
    }

    /** Returns whether the two classes were not connected yet, not even through others. */
    private boolean connect(Relation relation) {
        ClassId from = groups.computeIfAbsent(relation.from(), id -> id);
        ClassId to = groups.computeIfAbsent(relation.to(), id -> id);
        if (from.equals(to))
            return false;

        groups.replaceAll((id, group) -> group.equals(from) ? to : group);
        return true;
    }
}
