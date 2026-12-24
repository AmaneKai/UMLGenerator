package umlgen.typst;

import java.util.*;

import umlgen.model.*;

/** Keeps track of which classes relations connect, also through others. */
class ConnectedClasses {
    /** For each class with a relation, one class that stands for all it is connected to. */
    private final Map<ClassId, ClassId> groups = new HashMap<>();

    static ConnectedClasses by(List<Relation> relations) {
        ConnectedClasses connected = new ConnectedClasses();
        relations.forEach(connected::connect);
        return connected;
    }

    /** Returns whether the two classes were not connected yet. */
    boolean connect(Relation relation) {
        ClassId from = groups.computeIfAbsent(relation.from(), id -> id);
        ClassId to = groups.computeIfAbsent(relation.to(), id -> id);
        if (from.equals(to))
            return false;

        groups.replaceAll((id, group) -> group.equals(from) ? to : group);
        return true;
    }

    boolean hasRelation(ClassId id) {
        return groups.containsKey(id);
    }

    /** The same class for all that are connected. Only for classes with a relation. */
    ClassId group(ClassId id) {
        return groups.get(id);
    }
}
