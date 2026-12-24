package umlgen.typst;

import java.util.*;
import java.util.function.*;
import java.util.stream.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * Draws written relations as lines after all, where they fit into the finished layout. Classes
 * that are related should not look unrelated, so if nothing else joins them, a line may cross
 * others.
 */
class LineRestorer {
    private final Function<List<Relation>, List<Box>> boxes;
    private final LineAdder adder;
    private final List<Relation> drawn;
    private final List<Relation> written;
    private int crossings = 0;

    /** @param boxes gives the sizes that fit all texts, if these relations are written */
    LineRestorer(Function<List<Relation>, List<Box>> boxes, Layout layout, List<Relation> drawn,
                 List<Relation> written) {
        this.boxes = boxes;
        this.adder = new LineAdder(boxes.apply(written), layout);
        this.drawn = new ArrayList<>(drawn);
        this.written = new ArrayList<>(written);
    }

    /** A written relation, the way its line could run. */
    private record Candidate(Relation relation, Route route, int crossings) {}

    Drawing restore() {
        // Those that join separate groups choose first, so that the others cannot block them.
        drawAllThatFit(joining());
        joinGroups();
        drawAllThatFit(written);
        Layout layout = BoxTrimmer.trim(adder.layout(), boxes.apply(written));
        return new Drawing(drawn, written, layout, crossings, groupCount());
    }

    /** Classes that were never related to others do not count. */
    private int groupCount() {
        Map<ClassId, ClassId> groups = LinePriorities.groups(drawn);
        return (int) Stream.of(drawn, written).flatMap(List::stream)
                .flatMap(relation -> Stream.of(relation.from(), relation.to()))
                .map(id -> group(groups, id)).distinct().count();
    }

    private void drawAllThatFit(List<Relation> relations) {
        List<Relation> byImportance = relations.stream()
                .sorted(Comparator.comparing((Relation relation) -> !relation.kind().isToParent())
                        .thenComparing(relation -> !relation.kind().holdsOther()))
                .toList();
        for (Relation relation : byImportance) {
            adder.find(new RelationLine(relation).line())
                    .ifPresent(route -> draw(new Candidate(relation, route, 0)));
        }
    }

    private void joinGroups() {
        Optional<Candidate> best = bestJoining();
        while (best.isPresent()) {
            draw(best.get());
            best = bestJoining();
        }
    }

    private Optional<Candidate> bestJoining() {
        return joining().stream()
                .flatMap(relation -> adder.findAcross(new RelationLine(relation).line()).stream()
                        .map(route -> new Candidate(relation, route, adder.crossings(route))))
                .min(Comparator.comparingInt(Candidate::crossings)
                        .thenComparingDouble(candidate -> candidate.route().length()));
    }

    private void draw(Candidate candidate) {
        adder.add(candidate.route());
        drawn.add(candidate.relation());
        written.remove(candidate.relation());
        crossings += candidate.crossings();
    }

    /** The written relations between classes that no lines connect, not even through others. */
    private List<Relation> joining() {
        Map<ClassId, ClassId> groups = LinePriorities.groups(drawn);
        return written.stream().filter(relation -> !group(groups, relation.from())
                .equals(group(groups, relation.to()))).toList();
    }

    private static ClassId group(Map<ClassId, ClassId> groups, ClassId id) {
        return groups.getOrDefault(id, id);
    }
}
