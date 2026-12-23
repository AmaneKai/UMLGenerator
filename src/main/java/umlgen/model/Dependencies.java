package umlgen.model;

import java.util.*;

/** Which dependency arrows a diagram shows. Other relationships are always shown. */
public enum Dependencies {
    /** Leaves out an arrow when other arrows already lead from the one class to the other. */
    KEY,
    ALL,
    NONE;

    public List<Relation> filter(List<Relation> relations) {
        List<Relation> kept = new ArrayList<>(relations);
        if (this == ALL)
            return kept;

        for (Relation relation : relations) {
            if (relation.kind() != Relation.Kind.DEPENDENCY)
                continue;

            kept.remove(relation);
            // Checked one at a time, so classes that were connected always stay connected.
            if (this == KEY && !leadsTo(relation.from(), relation.to(), kept))
                kept.add(relation);
        }

        return kept;
    }

    private static boolean leadsTo(ClassId from, ClassId to, List<Relation> relations) {
        Set<ClassId> seen = new HashSet<>(Set.of(from));
        Deque<ClassId> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            ClassId current = open.pop();
            if (current.equals(to))
                return true;

            for (Relation relation : relations) {
                boolean leadsOn = relation.from().equals(current);
                if (leadsOn && seen.add(relation.to()))
                    open.push(relation.to());
            }
        }

        return false;
    }
}
