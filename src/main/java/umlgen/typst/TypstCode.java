package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.layout.*;

/** Writes values the way Typst code needs them. */
@UtilityClass
class TypstCode {
    static String number(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static String length(double points) {
        return number(points) + "pt";
    }

    static String string(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    static String array(List<String> items) {
        return items.stream().map(item -> item + ",").collect(Collectors.joining(" ", "(", ")"));
    }

    static String point(Point point) {
        return "(" + length(point.x()) + ", " + length(point.y()) + ")";
    }

    static String points(List<Point> points) {
        return points.stream().map(TypstCode::point).collect(Collectors.joining(", "));
    }
}
