package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * Draws a diagram without crossings, by writing the relations that do not fit into their classes.
 * That changes the boxes and leaves more room for the other lines, so it is repeated, moving only
 * some of them each time, until everything fits. Then those that do fit after all are drawn again.
 * How well that goes depends on where the boxes start, so all of it is tried several times.
 */
class CrossingFreeDrawing {
    /** Random starts for each round. */
    private static final int STARTS = 32;
    private static final int MOST_TRIES = 8;
    private static final int FEWEST_TRIES = 3;
    /** Large diagrams get fewer tries, to keep the time reasonable. */
    private static final int RELATIONS_TIMES_TRIES = 480;
    /** Up to this many are moved at once. Of more, only half, since the rest may fit after that. */
    private static final int FEW = 4;
    /**
     * With at most this part of the lines missing, the rest is kept as it is. Lower takes longer,
     * and gives up more lines that would have fit.
     */
    private static final double NEARLY_DONE = 0.25;

    private final List<ClassModel> classes;
    private final RandomStarts starts;
    private final RelationText texts;
    private final List<Relation> drawn;
    private final List<Relation> written = new ArrayList<>();

    private CrossingFreeDrawing(ClassDiagram diagram, RandomStarts starts) {
        this.classes = diagram.classes();
        this.starts = starts;
        this.texts = new RelationText(classes);
        this.drawn = new ArrayList<>(diagram.relations());
    }

    /** The most readable of several drawings. */
    static Drawing of(ClassDiagram diagram) {
        return IntStream.range(0, tries(diagram.relations().size())).parallel()
                .mapToObj(attempt -> new RandomStarts(attempt * STARTS, STARTS))
                .map(starts -> new CrossingFreeDrawing(diagram, starts).draw())
                .min(Comparator.comparingDouble(Drawing::score))
                .orElseThrow();
    }

    private static int tries(int relationCount) {
        int affordable = RELATIONS_TIMES_TRIES / Math.max(1, relationCount);
        return Math.max(FEWEST_TRIES, Math.min(MOST_TRIES, affordable));
    }

    private Drawing draw() {
        while (true) {
            List<LinePriority> priorities = LinePriorities.of(drawn);
            RoutingAttempt attempt = CrossingFreeLayout.layout(input(), priorities, starts);
            if (attempt.isComplete()) return finished(attempt.layout());

            // Always writes at least one, so this ends when no lines are left at the latest.
            List<Integer> missing = attempt.missing();
            boolean isNearlyDone = missing.size() <= Math.max(FEW, drawn.size() * NEARLY_DONE);
            if (!isNearlyDone) {
                write(selectToWrite(missing, LinePriorities.spare(drawn, missing), priorities));
                continue;
            }

            // All others fit already, so the boxes can stay about where they are.
            write(missing);
            RoutingAttempt finished = CrossingFreeLayout.layoutNear(
                    input(), LinePriorities.of(drawn), attempt.layout());
            if (finished.isComplete()) return finished(finished.layout());
        }
    }

    private Drawing finished(Layout layout) {
        return new LineRestorer(this::boxes, layout, drawn, written).restore();
    }

    private LayoutInput input() {
        return new LayoutInput(boxes(written),
                drawn.stream().map(relation -> new RelationLine(relation).line()).toList());
    }

    private List<Box> boxes(List<Relation> written) {
        Map<ClassId, List<Relation>> byClass = written.stream()
                .collect(Collectors.groupingBy(Relation::from));
        return classes.stream().map(model -> new ClassBlock(model,
                texts.of(byClass.getOrDefault(model.id(), List.of()))).box()).toList();
    }

    private List<Integer> selectToWrite(List<Integer> missing, List<Integer> spare,
                                        List<LinePriority> priorities) {
        // The last ones are the least important and the longest.
        if (spare.size() > FEW) return spare.subList(spare.size() / 2, spare.size());
        if (!spare.isEmpty()) return spare;

        // Only lines that matter are missing, so others have to make room, the minor ones first.
        List<Integer> others = IntStream.range(0, drawn.size()).boxed()
                .filter(line -> priorities.get(line) != LinePriority.ESSENTIAL)
                .sorted(Comparator.<Integer, LinePriority>comparing(priorities::get).reversed())
                .limit(missing.size())
                .toList();
        return others.isEmpty() ? missing : others;
    }

    private void write(List<Integer> lines) {
        // From the last one, so that the numbers of the others stay the same.
        for (int line : lines.stream().sorted(Comparator.reverseOrder()).toList()) {
            written.add(drawn.remove(line));
        }
    }
}
