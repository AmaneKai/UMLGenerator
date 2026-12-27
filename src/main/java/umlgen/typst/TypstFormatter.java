package umlgen.typst;

import java.util.*;

import lombok.*;
import lombok.experimental.*;

import umlgen.layout.*;
import umlgen.model.*;

/** Writes a class diagram as a Typst document that needs no packages, only the Inter font. */
@UtilityClass
public class TypstFormatter {
    public static String format(@NonNull ClassDiagram diagram, @NonNull Theme theme) {
        Drawing drawing = GroupedDrawing.of(diagram);
        Layout layout = drawing.layout();
        StringBuilder document = new StringBuilder(TypstTemplate.of(theme, layout));
        RelationText texts = new RelationText(diagram.classes());
        for (int i = 0; i < drawing.lines().size(); i++) {
            RelationLine line = drawing.lines().get(i);
            // Coordinates alone do not tell which line to change when correcting one by hand.
            document.append("\n// ").append(TypstCode.comment(texts.sentence(line.getRelation())))
                    .append('\n')
                    .append(line.typst(layout.routes().get(i), drawing.gaps(i)));
        }

        Iterator<Rect> places = layout.boxes().iterator();
        Map<ClassId, Rect> full = new HashMap<>();
        for (ClassModel model : diagram.classes()) {
            Rect place = places.next();
            full.put(model.id(), place);
            document.append(new ClassBlock(model).typst(place));
        }
        for (ClassCopy copy : drawing.copies())
            document.append(copy.typst(places.next(), full.get(copy.model().id())));

        return document.toString();
    }
}
