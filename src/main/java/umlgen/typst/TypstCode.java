package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.layout.*;

/** Writes values the way Typst code needs them. */
@UtilityClass
class TypstCode {
    static String number(double value) {
        if (!Double.isFinite(value))
            throw new IllegalArgumentException("not a finite number: " + value);
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static String length(double points) {
        return number(points) + "pt";
    }

    static String string(String text) {
        return '"' + text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t") + '"';
    }

    static String comment(String text) {
        return text.replaceAll("[\\r\\n\\u000B\\u000C\\u0085\\u2028\\u2029]+", " ");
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
