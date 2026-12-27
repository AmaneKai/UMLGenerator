package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import umlgen.layout.*;
import umlgen.model.*;

/**
 * Draws one connected part of a diagram. Where a line would cross others, it leads to a small copy
 * of the class instead, except for inheritance and for lines that keep the classes connected.
 */
class ConnectedDrawing {
    /** Least space between boxes. It grows with every attempt, if not everything fits. */
    private static final int GAP = 100;
    /** Added to the height of a box for each of its lines, with every attempt after the first. */
    private static final int LINE_ROOM = 30;
    private static final int MOST_ATTEMPTS = 6;

    private final Map<ClassId, ClassModel> classes = new LinkedHashMap<>();
    private final Map<ClassId, Box> baseBoxes;
    /** By identity, since two relations can have lines with the same ends and texts. */
    private final Map<Line, RelationLine> lines = new IdentityHashMap<>();
    private final List<Line> needed = new ArrayList<>();
    /** Lines that may also lead to a copy, because they connect nothing new. */
    private final List<Line> optional = new ArrayList<>();
    private final Map<String, ClassCopy> copies = new LinkedHashMap<>();
    private final LineDrawing drawing;

    static Drawing of(ClassDiagram diagram) {
        Map<ClassId, Box> baseBoxes = new LinkedHashMap<>();
        diagram.classes().forEach(model -> baseBoxes.put(model.id(), new ClassBlock(model).box()));
        for (int extraRoom = 0; extraRoom < MOST_ATTEMPTS; extraRoom++) {
            ConnectedDrawing attempt = new ConnectedDrawing(diagram, baseBoxes, extraRoom);
            if (attempt.addCopies())
                return attempt.finished();
        }
        throw new IllegalStateException("no room for all relations, please report this");
    }

    private ConnectedDrawing(ClassDiagram diagram, Map<ClassId, Box> baseBoxes, int extraRoom) {
        this.baseBoxes = baseBoxes;
        diagram.classes().forEach(model -> classes.put(model.id(), model));
        sort(diagram.relations());
        List<Box> boxes = diagram.classes().stream()
                .map(model -> roomyBox(baseBoxes.get(model.id()), model.id(),
                        diagram.relations(), extraRoom)).toList();
        drawing = FewestCrossings.draw(new LayoutInput(boxes, needed), optional,
                GAP * (1 + extraRoom));
    }

    /** Height that no line needs in the end is taken away again. */
    private static Box roomyBox(Box box, ClassId id, List<Relation> relations, int extraRoom) {
        long ends = relations.stream().flatMap(relation ->
                Stream.of(relation.from(), relation.to())).filter(id::equals).count();
        double height = box.size().height() + ends * LINE_ROOM * extraRoom;
        return new Box(box.id(), new Size(box.size().width(), height));
    }

    private void sort(List<Relation> relations) {
        Map<Boolean, List<Relation>> byUse = relations.stream().collect(Collectors
                .partitioningBy(relation -> relation.kind() == Relation.Kind.DEPENDENCY));
        byUse.get(false).forEach(relation -> needed.add(line(relation)));
        ConnectedClasses connected = ConnectedClasses.by(byUse.get(false));
        for (Relation use : byUse.get(true))
            (connected.connect(use) ? needed : optional).add(line(use));
    }

    private Line line(Relation relation) {
        return register(RelationLine.toClass(relation));
    }

    private Line register(RelationLine relationLine) {
        Line line = relationLine.line();
        lines.put(line, relationLine);
        return line;
    }

    /** For all lines that are not drawn. Returns whether there was room for them. */
    private boolean addCopies() {
        Set<Line> drawn = Collections.newSetFromMap(new IdentityHashMap<>());
        drawn.addAll(drawing.lines());
        Map<ClassId, List<Relation>> missing = Stream.of(needed, optional).flatMap(List::stream)
                .filter(line -> !drawn.contains(line)).map(line -> lines.get(line).getRelation())
                .collect(Collectors.groupingBy(Relation::from, TreeMap::new, Collectors.toList()));
        BoxAdder adder = new BoxAdder(drawing);
        // The classes with the most of them are the hardest to find room around.
        return missing.values().stream()
                .sorted(Comparator.comparing(relations -> -relations.size()))
                .flatMap(List::stream).allMatch(relation -> addCopy(relation, adder));
    }

    private boolean addCopy(Relation relation, BoxAdder adder) {
        for (ClassCopy copy : copies.values()) {
            if (!copy.model().id().equals(relation.to()))
                continue;
            RelationLine relationLine = RelationLine.toCopy(relation, copy.boxId());
            Line line = relationLine.line();
            if (adder.addIfNear(line)) {
                lines.put(line, relationLine);
                return true;
            }
        }

        ClassCopy copy = new ClassCopy(nextCopyId(relation.to()), classes.get(relation.to()));
        RelationLine relationLine = RelationLine.toCopy(relation, copy.boxId());
        Line line = relationLine.line();
        if (!adder.add(line, copy.box()))
            return false;
        copies.put(copy.boxId(), copy);
        lines.put(line, relationLine);
        return true;
    }

    private String nextCopyId(ClassId target) {
        int index = copies.size();
        while (true) {
            String candidate = target + " copy " + index++;
            boolean taken = copies.containsKey(candidate)
                    || classes.keySet().stream().anyMatch(existing -> existing.value().equals(candidate));
            if (!taken)
                return candidate;
        }
    }

    private Drawing finished() {
        List<Box> boxes = Stream.concat(
                baseBoxes.values().stream(),
                copies.values().stream().map(ClassCopy::box)).toList();
        Layout trimmed = BoxTrimmer.trim(drawing.layout(), boxes);
        Layout compact = LayoutCompactor.compact(trimmed,
                new LayoutInput(boxes, drawing.lines()));
        return new Drawing(drawing.lines().stream().map(lines::get).toList(),
                List.copyOf(copies.values()), compact);
    }
}
