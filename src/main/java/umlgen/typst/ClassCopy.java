package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * A small box for a class that is drawn in full elsewhere. UML allows showing a class more than
 * once. A box without its other sections says that they are hidden, not that they are empty.
 *
 * @param boxId different for every copy
 */
record ClassCopy(String boxId, ClassModel model) {
    Box box() {
        return new Box(boxId, new ClassBlock(model).headerSize());
    }

    /** @param full where the class is drawn in full, which a click on the copy leads to */
    String typst(Rect place, Rect full) {
        String position = Stream.of(place.x(), place.y(), place.width(), place.height(),
                full.x(), full.y()).map(TypstCode::length).collect(Collectors.joining(", "));
        return "\n#copy(" + position + ", " + new ClassBlock(model).header() + ")\n";
    }
}
