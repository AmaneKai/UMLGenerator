package umlgen.typst;

import java.util.*;

import lombok.experimental.*;

import umlgen.layout.*;
import umlgen.model.*;

/** Writes a class diagram as a Typst document that needs no packages, only the Inter font. */
@UtilityClass
public class TypstFormatter {
    public static String format(ClassDiagram diagram, LayoutStyle style, Theme theme) {
        Drawing drawing = style == LayoutStyle.NO_CROSSINGS
                ? CrossingFreeDrawing.of(diagram)
                : draw(diagram, style);
        return write(diagram.classes(), drawing, theme);
    }

    private static Drawing draw(ClassDiagram diagram, LayoutStyle style) {
        LayoutInput input = new LayoutInput(
                diagram.classes().stream()
                        .map(model -> new ClassBlock(model, List.of()).box()).toList(),
                diagram.relations().stream()
                        .map(relation -> new RelationLine(relation).line()).toList());
        return new Drawing(diagram.relations(), Map.of(), DiagramLayout.layout(input, style));
    }

    private static String write(List<ClassModel> classes, Drawing drawing, Theme theme) {
        Layout layout = drawing.layout();
        StringBuilder document = new StringBuilder(TypstTemplate.of(theme, layout));
        for (int i = 0; i < drawing.drawn().size(); i++) {
            List<List<Point>> others = new ArrayList<>();
            layout.routes().forEach(route -> others.add(route.points()));
            others.remove(i);
            document.append(new RelationLine(drawing.drawn().get(i))
                    .typst(layout.routes().get(i), others));
        }
        for (int i = 0; i < classes.size(); i++) {
            ClassModel model = classes.get(i);
            document.append(new ClassBlock(model, drawing.writtenIn(model))
                    .typst(layout.boxes().get(i)));
        }
        return document.toString();
    }
}
