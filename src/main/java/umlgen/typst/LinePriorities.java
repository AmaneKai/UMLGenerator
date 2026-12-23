package umlgen.typst;

import java.util.*;

import lombok.*;

import umlgen.layout.*;
import umlgen.model.*;

/** Decides which relations matter most when not all of them can be drawn. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
class LinePriorities {
    /** For each class, one class that stands for all it is connected to so far. */
    private final Map<ClassId, ClassId> groups = new HashMap<>();

    static List<LinePriority> of(List<Relation> relations) {
        LinePriorities priorities = new LinePriorities();
        LinePriority[] result = new LinePriority[relations.size()];
        // "Use" lines come last, so they only connect classes that nothing else does.
        for (boolean isUse : new boolean[]{false, true}) {
            for (int i = 0; i < result.length; i++) {
                if (isUse(relations.get(i)) == isUse) result[i] = priorities.next(relations.get(i));
            }
        }
        return List.of(result);
    }

    private static boolean isUse(Relation relation) {
        return relation.kind() == Relation.Kind.DEPENDENCY;
    }

    private LinePriority next(Relation relation) {
        ClassId from = groups.computeIfAbsent(relation.from(), id -> id);
        ClassId to = groups.computeIfAbsent(relation.to(), id -> id);
        if (from.equals(to)) {
            return isUse(relation) ? LinePriority.OPTIONAL : LinePriority.IMPORTANT;
        }
        groups.replaceAll((id, group) -> group.equals(from) ? to : group);
        return LinePriority.CONNECTING;
    }
}
