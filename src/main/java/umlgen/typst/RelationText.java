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
        String verb = switch (relation.kind()) {
            case INHERITANCE -> "extends";
            case IMPLEMENTATION -> "implements";
            case DEPENDENCY -> "uses";
            case ASSOCIATION, AGGREGATION -> "has " + relation.multiplicity();
            case COMPOSITION -> "owns " + relation.multiplicity();
        };
        return names.get(relation.from()) + " " + verb + " " + names.get(relation.to());
    }
}
