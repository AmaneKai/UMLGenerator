package umlgen.typst;

import lombok.experimental.*;

import umlgen.layout.*;
import umlgen.model.*;

/** Writes a class diagram as a Typst document that needs no packages, only the Inter font. */
@UtilityClass
public class TypstFormatter {
    public static String format(ClassDiagram diagram, Theme theme) {
        Drawing drawing = CrossingFreeDrawing.of(diagram);
        Layout layout = drawing.layout();
        StringBuilder document = new StringBuilder(TypstTemplate.of(theme, layout));
        for (int i = 0; i < drawing.drawn().size(); i++) {
            document.append(new RelationLine(drawing.drawn().get(i))
                    .typst(layout.routes().get(i)));
        }

        for (int i = 0; i < diagram.classes().size(); i++) {
            ClassModel model = diagram.classes().get(i);
            document.append(new ClassBlock(model, drawing.writtenIn(model))
                    .typst(layout.boxes().get(i)));
        }

        return document.toString();
    }
}
