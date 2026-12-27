package umlgen.layout;

import java.util.*;
import java.util.stream.*;

import umlgen.layout.LayoutParts.*;

/**
 * Moves every part of a layout as far to the left as the parts beside it allow, and then uses the
 * space that is left over to make lines shorter.
 */
class WidthCompactor {
    private static final double BOX_GAP = 60;
    private static final double BOX_TO_LINE = 30;
    private static final double LINE_GAP = 20;
    private static final double TEXT_GAP = 6;
    private static final double TOLERANCE = 0.001;
    private static final int SHORTENING_ROUNDS = 60;

    /** The second part has to move at least this much further to the right than the first one. */
    private record Limit(int before, int after, double distance) {}

    /** Another part, and how much further than that one to move for a line without length. */
    private record Pull(int part, double added) {}

    private final LayoutParts parts;
    private final Map<Integer, List<Limit>> limitsBefore;
    private final Map<Integer, List<Limit>> limitsAfter;
    /** How far to the right each part goes. */
    private final double[] moves;
    /** The least that each part may move, to stay on the page. */
    private final double[] least;

    WidthCompactor(LayoutParts parts) {
        this.parts = parts;
        Collection<Limit> limits = limits();
        limitsBefore = limits.stream().collect(
                Collectors.groupingBy(Limit::after, LinkedHashMap::new, Collectors.toList()));
        limitsAfter = limits.stream().collect(
                Collectors.groupingBy(Limit::before, LinkedHashMap::new, Collectors.toList()));
        least = new double[parts.numberCount()];
        Arrays.fill(least, Double.NEGATIVE_INFINITY);
        for (Item item : parts.items())
            least[item.part()] = Math.max(least[item.part()], Layout.PAGE_MARGIN - item.rect().x());
        moves = least.clone();
        for (int part = 0; part < moves.length; part++) {
            if (Double.isInfinite(moves[part]))
                moves[part] = 0;
        }
    }

    Layout compact() {
        if (parts.items().isEmpty())
            return parts.layout();

        moveLeft();
        double right = parts.items().stream()
                .mapToDouble(item -> item.rect().right() + moves[item.part()]).max().orElse(0);
        shortenLines(right);
        return parts.moved(moves, right + Layout.PAGE_MARGIN);
    }

    /** The strictest limit for each pair of parts that are beside each other. */
    private Collection<Limit> limits() {
        record Pair(int before, int after) {}
        Map<Pair, Limit> strictest = new LinkedHashMap<>();
        for (Item item : parts.items()) {
            for (Item other : parts.items()) {
                if (item.part() == other.part() || !areBeside(item, other))
                    continue;

                double now = other.rect().x() - item.rect().right();
                // Never more space than now, so that the current layout always stays possible.
                double distance = Math.min(0, gap(item.kind(), other.kind()) - now);
                strictest.merge(new Pair(item.part(), other.part()),
                        new Limit(item.part(), other.part(), distance),
                        (a, b) -> a.distance() >= b.distance() ? a : b);
            }
        }
        return strictest.values();
    }

    /** Whether the other item is to the right, and close enough in height to get in the way. */
    private static boolean areBeside(Item item, Item other) {
        if (item.rect().right() > other.rect().x() + TOLERANCE)
            return false;

        double apart = Math.max(item.rect().y() - other.rect().bottom(),
                other.rect().y() - item.rect().bottom());
        return apart <= gap(item.kind(), other.kind()) - TOLERANCE;
    }

    private static double gap(Kind kind, Kind other) {
        if (kind == Kind.SMALL || other == Kind.SMALL)
            return TEXT_GAP;
        if (kind == Kind.BOX && other == Kind.BOX)
            return BOX_GAP;

        return kind == Kind.LINE && other == Kind.LINE ? LINE_GAP : BOX_TO_LINE;
    }

    /** Ends, since no part ever has to go further to the right than in the current layout. */
    private void moveLeft() {
        Deque<Integer> open = new ArrayDeque<>(limitsAfter.keySet());
        Set<Integer> waiting = new HashSet<>(open);
        while (!open.isEmpty()) {
            int part = open.poll();
            waiting.remove(part);
            for (Limit limit : limitsAfter.getOrDefault(part, List.of())) {
                double needed = moves[part] + limit.distance();
                if (needed <= moves[limit.after()] + TOLERANCE)
                    continue;

                moves[limit.after()] = needed;
                if (waiting.add(limit.after()))
                    open.add(limit.after());
            }
        }
    }

    private void shortenLines(double right) {
        double[] most = new double[moves.length];
        Arrays.fill(most, Double.POSITIVE_INFINITY);
        for (Item item : parts.items())
            most[item.part()] = Math.min(most[item.part()], right - item.rect().right());

        Map<Integer, List<Pull>> pulls = new TreeMap<>();
        for (Link link : parts.links()) {
            if (Double.isInfinite(least[link.left()]) || Double.isInfinite(least[link.right()]))
                continue;
            pulls.computeIfAbsent(link.left(), part -> new ArrayList<>())
                    .add(new Pull(link.right(), link.length()));
            pulls.computeIfAbsent(link.right(), part -> new ArrayList<>())
                    .add(new Pull(link.left(), -link.length()));
        }
        for (int round = 0; round < SHORTENING_ROUNDS; round++)
            pulls.forEach((part, wanted) -> follow(part, wanted, most[part]));
    }

    /** Moves one part to the middle of where its lines want it, as far as the others allow. */
    private void follow(int part, List<Pull> pulls, double farthest) {
        double lowest = limitsBefore.getOrDefault(part, List.of()).stream()
                .mapToDouble(limit -> moves[limit.before()] + limit.distance())
                .reduce(least[part], Math::max);
        double highest = limitsAfter.getOrDefault(part, List.of()).stream()
                .mapToDouble(limit -> moves[limit.after()] - limit.distance())
                .reduce(farthest, Math::min);
        // A corner of a level line belongs to nothing with a size, and so has no limits.
        if (lowest > highest || Double.isInfinite(lowest))
            return;

        double[] wanted = pulls.stream()
                .mapToDouble(pull -> moves[pull.part()] + pull.added()).sorted().toArray();
        double middle = (wanted[(wanted.length - 1) / 2] + wanted[wanted.length / 2]) / 2;
        moves[part] = Math.max(lowest, Math.min(highest, middle));
    }
}
