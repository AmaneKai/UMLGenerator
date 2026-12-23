package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import umlgen.model.*;

/**
 * Splits a diagram where no relations lead from one part to the other, since small diagrams are
 * much faster to lay out than one large one.
 *
 * @param connected the classes and relations of each part
 * @param lone      the classes without any relations
 */
record DiagramGroups(List<ClassDiagram> connected, List<ClassModel> lone) {
    static DiagramGroups of(ClassDiagram diagram) {
        Map<ClassId, ClassId> groups = LinePriorities.groups(diagram.relations());
        List<ClassModel> lone = diagram.classes().stream()
                .filter(model -> !groups.containsKey(model.id())).toList();

        Map<ClassId, List<ClassModel>> classes = diagram.classes().stream()
                .filter(model -> groups.containsKey(model.id()))
                .collect(Collectors.groupingBy(model -> groups.get(model.id()),
                        LinkedHashMap::new, Collectors.toList()));
        Map<ClassId, List<Relation>> relations = diagram.relations().stream()
                .collect(Collectors.groupingBy(relation -> groups.get(relation.from())));
        List<ClassDiagram> connected = classes.keySet().stream()
                .map(group -> new ClassDiagram(classes.get(group), relations.get(group)))
                .toList();
        return new DiagramGroups(connected, lone);
    }
}
