package umlgen.layout;

import java.util.*;

/** How large boxes in rows or columns have to be, so that all their lines fit. */
class LayeredBoxSizes {
    /** Room each line gets where it meets a box, so that neighbouring arrowheads stay apart. */
    static final double LINE_GAP = 16.0;

    private final boolean inColumns;
    private final Map<String, Integer> lineEnds = new HashMap<>();
    private final Map<String, Double> lineGaps = new HashMap<>();
    private final Map<String, Integer> loops = new HashMap<>();
    private final Map<String, Double> loopGaps = new HashMap<>();

    LayeredBoxSizes(List<Line> lines, boolean inColumns) {
        this.inColumns = inColumns;
        for (Line line : lines) {
            lineEnds.merge(line.above(), 1, Integer::sum);
            lineEnds.merge(line.below(), 1, Integer::sum);
            lineGaps.merge(line.below(), lineGap(line), Math::max);
            if (!line.isLoop())
                continue;

            loops.merge(line.above(), 1, Integer::sum);
            loopGaps.merge(line.above(), loopGap(line), Math::max);
        }
    }

    Size sizeOf(Box box) {
        String id = box.id();
        double forLines = (lineEnds.getOrDefault(id, 0) + 1) * lineGaps.getOrDefault(id, LINE_GAP);
        // Loops are drawn on a side without other lines, one inside the other.
        double forLoops = (2 * loops.getOrDefault(id, 0) + 1) * loopGaps.getOrDefault(id, LINE_GAP);
        return new Size(Math.max(box.size().width(), inColumns ? forLoops : forLines),
                Math.max(box.size().height(), inColumns ? forLines : forLoops));
    }

    /** Text at the end of a line needs room before the next line. */
    private double lineGap(Line line) {
        if (line.end() == null)
            return LINE_GAP;

        return LINE_GAP + (inColumns ? line.end().height() : line.end().width());
    }

    /** In columns the text of a loop is above the box, and the next loop has to fit around it. */
    private double loopGap(Line line) {
        if (!inColumns)
            return LINE_GAP;

        return Math.max(LINE_GAP, Math.max(width(line.label()), width(line.end())) / 2);
    }

    private static double width(Size text) {
        return text == null ? 0 : text.width();
    }
}
