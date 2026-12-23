package umlgen.model;

import java.util.*;

import lombok.*;

/** Classes and how they are related. Every relation is between two classes in the diagram. */
public record ClassDiagram(@NonNull List<ClassModel> classes, @NonNull List<Relation> relations) {
    public ClassDiagram {
        classes = List.copyOf(classes);
        relations = List.copyOf(relations);

        Set<ClassId> ids = new HashSet<>();
        for (ClassModel model : classes) {
            if (!ids.add(model.id())) {
                throw new IllegalArgumentException("two classes named " + model.id());
            }
        }
        for (Relation relation : relations) {
            if (!ids.contains(relation.from()) || !ids.contains(relation.to())) {
                throw new IllegalArgumentException("a class is missing for " + relation);
            }
        }
    }

    public ClassDiagram withoutMethods() {
        return new ClassDiagram(
                classes.stream().map(ClassModel::withoutMethods).toList(), relations);
    }

    public ClassDiagram showing(@NonNull Dependencies dependencies) {
        return new ClassDiagram(classes, dependencies.filter(relations));
    }
}
