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
        // One after the other, since each of them already keeps all processors busy.
        List<Drawing> drawings = groups.connected().stream().map(ConnectedDrawing::of).toList();
        List<Layout> parts = new ArrayList<>(drawings.stream().map(Drawing::layout).toList());
        if (!groups.lone().isEmpty()) {
            double widest = parts.stream().mapToDouble(Layout::width).max().orElse(0);
            parts.add(PagePacker.packBoxes(groups.lone().stream()
                    .map(model -> new ClassBlock(model).box().size()).toList(), widest));
        }

        List<ClassCopy> copies = drawings.stream()
                .flatMap(drawing -> drawing.copies().stream()).toList();
        return new Drawing(
                drawings.stream().flatMap(drawing -> drawing.lines().stream()).toList(), copies,
                inOrder(PagePacker.pack(parts, 0), groups, drawings, diagram.classes()));
    }

    /** The same layout, with the boxes of all classes first, in the order of the diagram. */
    private static Layout inOrder(Layout page, DiagramGroups groups, List<Drawing> drawings,
                                  List<ClassModel> classes) {
        Iterator<Rect> places = page.boxes().iterator();
        Map<ClassId, Rect> full = new HashMap<>();
        List<Rect> copies = new ArrayList<>();
        for (int i = 0; i < drawings.size(); i++) {
            groups.connected().get(i).classes()
                    .forEach(model -> full.put(model.id(), places.next()));
            drawings.get(i).copies().forEach(copy -> copies.add(places.next()));
        }
        groups.lone().forEach(model -> full.put(model.id(), places.next()));

        List<Rect> boxes = Stream.concat(
                classes.stream().map(model -> full.get(model.id())), copies.stream()).toList();
        return new Layout(page.width(), page.height(), boxes, page.routes());
    }
}
