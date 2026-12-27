package umlgen.model;

import java.util.*;

import lombok.*;

/** Which dependency arrows a diagram shows. Other relationships are always shown. */
public enum Dependencies {
    /** Leaves out an arrow when other arrows already lead from the one class to the other. */
    KEY,
    ALL,
    NONE;

    public List<Relation> filter(@NonNull List<Relation> relations) {
        List<Relation> copy = List.copyOf(relations);
        if (this == ALL)
            return copy;
        if (this == NONE)
            return copy.stream()
                    .filter(relation -> relation.kind() != Relation.Kind.DEPENDENCY).toList();

        Map<ClassId, Map<ClassId, Integer>> outgoing = new HashMap<>();
        for (Relation relation : copy)
            addEdge(outgoing, relation.from(), relation.to());

        List<Relation> kept = new ArrayList<>(copy.size());
        for (Relation relation : copy) {
            if (relation.kind() != Relation.Kind.DEPENDENCY) {
                kept.add(relation);
                continue;
            }

            removeEdge(outgoing, relation.from(), relation.to());
            // Checked one at a time, so classes that were connected always stay connected.
            if (!leadsTo(relation.from(), relation.to(), outgoing)) {
                addEdge(outgoing, relation.from(), relation.to());
                kept.add(relation);
            }
        }

        return List.copyOf(kept);
    }

    private static void addEdge(Map<ClassId, Map<ClassId, Integer>> outgoing,
                                ClassId from, ClassId to) {
        outgoing.computeIfAbsent(from, ignored -> new HashMap<>()).merge(to, 1, Integer::sum);
    }

    private static void removeEdge(Map<ClassId, Map<ClassId, Integer>> outgoing,
                                   ClassId from, ClassId to) {
        Map<ClassId, Integer> targets = outgoing.get(from);
        if (targets == null)
            return;
        targets.computeIfPresent(to, (ignored, count) -> count > 1 ? count - 1 : null);
    }

    /** Whether a non-empty path leads from {@code from} to {@code to}. */
    private static boolean leadsTo(ClassId from, ClassId to,
                                   Map<ClassId, Map<ClassId, Integer>> outgoing) {
        Set<ClassId> seen = new HashSet<>();
        Deque<ClassId> open = new ArrayDeque<>();
        open.push(from);
        while (!open.isEmpty()) {
            ClassId current = open.pop();
            Map<ClassId, Integer> nexts = outgoing.get(current);
            if (nexts == null)
                continue;
            for (ClassId next : nexts.keySet()) {
                if (next.equals(to))
                    return true;
                if (seen.add(next))
                    open.push(next);
            }
        }

        return false;
    }
}
