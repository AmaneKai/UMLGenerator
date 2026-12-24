package umlgen.typst;

import lombok.experimental.*;

import umlgen.layout.*;
import umlgen.model.*;

/** Writes a class diagram as a Typst document that needs no packages, only the Inter font. */
@UtilityClass
public class TypstFormatter {
    public static String format(ClassDiagram diagram, Theme theme) {
        Drawing drawing = GroupedDrawing.of(diagram);
        Layout layout = drawing.layout();
        StringBuilder document = new StringBuilder(TypstTemplate.of(theme, layout));
        RelationText texts = new RelationText(diagram.classes());
        for (int i = 0; i < drawing.drawn().size(); i++) {
            Relation relation = drawing.drawn().get(i);
            // Coordinates alone do not tell which line to change when correcting one by hand.
            document.append("\n// ").append(texts.sentence(relation)).append('\n')
                    .append(new RelationLine(relation).typst(layout.routes().get(i)));
        }

        for (int i = 0; i < diagram.classes().size(); i++) {
            ClassModel model = diagram.classes().get(i);
            document.append(new ClassBlock(model, texts.of(drawing.writtenIn(model)))
                    .typst(layout.boxes().get(i)));
        }

        return document.toString();
    }
}
