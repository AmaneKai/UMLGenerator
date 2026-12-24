package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.layout.*;
import umlgen.model.*;

/** Draws each connected part of a diagram on its own, and then puts them on one page. */
@UtilityClass
class GroupedDrawing {
    static Drawing of(ClassDiagram diagram) {
        DiagramGroups groups = DiagramGroups.of(diagram);
        List<Drawing> drawings = groups.connected().parallelStream()
                .map(CrossingFreeDrawing::of).toList();
        List<Layout> parts = new ArrayList<>(drawings.stream().map(Drawing::layout).toList());
        List<ClassModel> classes = new ArrayList<>(groups.connected().stream()
                .flatMap(group -> group.classes().stream()).toList());
        if (!groups.lone().isEmpty()) {
            double widest = parts.stream().mapToDouble(Layout::width).max().orElse(0);
            parts.add(PagePacker.packBoxes(groups.lone().stream()
                    .map(model -> new ClassBlock(model, List.of()).box().size()).toList(), widest));
            classes.addAll(groups.lone());
        }

        List<Relation> drawn = drawings.stream().flatMap(part -> part.drawn().stream()).toList();
        List<Relation> written = drawings.stream()
                .flatMap(part -> part.written().stream()).toList();
        return new Drawing(drawn, written,
                inOrder(PagePacker.pack(parts, 0), classes, diagram.classes()),
                drawings.stream().mapToInt(Drawing::crossings).sum(),
                drawings.stream().mapToInt(Drawing::groups).sum());
    }

    /** The same layout, with the boxes in the order of the diagram. */
    private static Layout inOrder(Layout layout, List<ClassModel> current,
                                  List<ClassModel> wanted) {
        Map<ClassId, Rect> boxes = new HashMap<>();
        for (int i = 0; i < current.size(); i++)
            boxes.put(current.get(i).id(), layout.boxes().get(i));
        return new Layout(layout.width(), layout.height(),
                wanted.stream().map(model -> boxes.get(model.id())).toList(), layout.routes());
    }
}
