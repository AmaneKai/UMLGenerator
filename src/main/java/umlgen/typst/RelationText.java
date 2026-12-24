package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import umlgen.model.*;

/** Says in words what a relation means, with the names of the classes as shown in their boxes. */
class RelationText {
    private final Map<ClassId, String> names;

    RelationText(List<ClassModel> classes) {
        this.names = classes.stream().collect(Collectors.toMap(ClassModel::id, ClassModel::name));
    }

    /** Such as "Shop has 0..* Order". */
    String sentence(Relation relation) {
        return names.get(relation.from()) + " " + withoutSubject(relation);
    }

    List<String> of(List<Relation> relations) {
        return relations.stream().map(this::withoutSubject).toList();
    }

    /** Such as "has 0..* Order", for a text inside the box of the first class. */
    String withoutSubject(Relation relation) {
        String target = names.get(relation.to());
        return switch (relation.kind()) {
            case INHERITANCE -> "extends " + target;
            case IMPLEMENTATION -> "implements " + target;
            case DEPENDENCY -> "uses " + target;
            case ASSOCIATION, AGGREGATION -> "has " + relation.multiplicity() + " " + target;
            case COMPOSITION -> "owns " + relation.multiplicity() + " " + target;
        };
    }
}
