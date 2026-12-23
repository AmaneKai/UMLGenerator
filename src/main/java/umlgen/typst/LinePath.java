package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.layout.*;

/** Turns a route into Typst curve commands. */
@UtilityClass
class LinePath {
    static String of(List<Point> points) {
        if (points.isEmpty())
            throw new IllegalArgumentException("a line without points");

        String start = "curve.move(" + TypstCode.point(points.get(0)) + ")";
        Stream<String> parts = points.stream().skip(1)
                .map(point -> "curve.line(" + TypstCode.point(point) + ")");
        return Stream.concat(Stream.of(start), parts).collect(Collectors.joining(", "));
    }
}
