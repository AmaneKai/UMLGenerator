package umlgen.layout;

import java.util.*;
import java.util.stream.*;

/**
 * Moves single boxes to places where fewer lines cross. At first it also accepts moves that make
 * it a little worse, so that it does not get stuck. This is known as simulated annealing. Lines
 * count as straight here, which is quick and close enough to compare places.
 */
class BoxShuffler {
    /** Chances to move for each box, up to a limit that keeps large diagrams fast. */
    private static final int MOVES_PER_BOX = 6_000;
    private static final int MOST_MOVES = 400_000;
    /** How much worse a move may be, in crossings, at the start and at the end. */
    private static final double FIRST_HEAT = 3;
    private static final double LAST_HEAT = 0.05;

    /** This much line length is as bad as one crossing. */
    private static final double LENGTH_PER_CROSSING = 1500;
    /** At this distance from the middle of the page, a box is as bad as one crossing. */
    private static final double FAR_FROM_MIDDLE = 2236;

    private static final double SHORTEST_REACH = 200;
    private static final double ADDED_REACH = 1500;
    /** One out of this many moves starts from the box itself, not from one it has a line to. */
    private static final int OWN_PLACE_CHANCE = 3;

    private final BoxGraph graph;
    private final Centers centers;
    private final int gap;
    private final Random random;
    /** The lines of each box, without those that lead back to it. */
    private final int[][] linesOf;
    private final double middleX;
    private final double middleY;

    /** @param start with all boxes at least the gap apart, which stays that way */
    BoxShuffler(BoxGraph graph, Centers start, int gap, Random random) {
        this.graph = graph;
        this.centers = start.copy();
        this.gap = gap;
        this.random = random;
        linesOf = IntStream.range(0, graph.boxCount()).mapToObj(this::linesOf)
                .toArray(int[][]::new);
        middleX = Arrays.stream(start.x()).average().orElse(0);
        middleY = Arrays.stream(start.y()).average().orElse(0);
    }

    private int[] linesOf(int box) {
        return IntStream.range(0, graph.lineCount())
                .filter(line -> !graph.isLoop(line) && graph.otherEnd(line, box) >= 0).toArray();
    }

    Centers centers() {
        return centers;
    }

    void shuffle() {
        int moves = Math.min(MOST_MOVES, graph.boxCount() * MOVES_PER_BOX);
        for (int move = 0; move < moves; move++) {
            int box = random.nextInt(graph.boxCount());
            if (linesOf[box].length > 0)
                tryToMove(box, move / (double) moves);
        }
    }

    private void tryToMove(int box, double progress) {
        double oldX = centers.x()[box];
        double oldY = centers.y()[box];
        move(box, SHORTEST_REACH + ADDED_REACH * (1 - progress));
        if (isTooClose(box)) {
            centers.x()[box] = oldX;
            centers.y()[box] = oldY;
            return;
        }

        double newX = centers.x()[box];
        double newY = centers.y()[box];
        double newCost = cost(box);
        centers.x()[box] = oldX;
        centers.y()[box] = oldY;
        double oldCost = cost(box);
        double heat = FIRST_HEAT * Math.pow(LAST_HEAT / FIRST_HEAT, progress);
        if (newCost - oldCost <= acceptableRise(heat)) {
            centers.x()[box] = newX;
            centers.y()[box] = newY;
        }
    }

    /** Usually about as much as the heat, and rarely a lot more. */
    private double acceptableRise(double heat) {
        return -heat * Math.log(random.nextDouble());
    }

    /** To somewhere around its place, or around a box that it has a line to. */
    private void move(int box, double reach) {
        int[] lines = linesOf[box];
        boolean staysNear = random.nextInt(OWN_PLACE_CHANCE) == 0;
        int near = staysNear ? box
                : graph.otherEnd(lines[random.nextInt(lines.length)], box);
        centers.x()[box] = centers.x()[near] + random.nextGaussian() * reach;
        centers.y()[box] = centers.y()[near] + random.nextGaussian() * reach;
    }

    private boolean isTooClose(int box) {
        for (int other = 0; other < graph.boxCount(); other++) {
            double closestX = (graph.width(box) + graph.width(other)) / 2 + gap;
            double closestY = (graph.height(box) + graph.height(other)) / 2 + gap;
            if (other != box && Math.abs(centers.x()[box] - centers.x()[other]) < closestX
                    && Math.abs(centers.y()[box] - centers.y()[other]) < closestY)
                return true;
        }
        return false;
    }

    /** What one box adds to crossings, line lengths and the size of the page. */
    private double cost(int box) {
        double awayX = (centers.x()[box] - middleX) / FAR_FROM_MIDDLE;
        double awayY = (centers.y()[box] - middleY) / FAR_FROM_MIDDLE;
        double cost = awayX * awayX + awayY * awayY;
        for (int line : linesOf[box])
            cost += crossings(line) + length(line) / LENGTH_PER_CROSSING;
        return cost;
    }

    /** How often all lines cross. */
    int crossings() {
        return IntStream.range(0, graph.lineCount()).map(this::crossings).sum() / 2;
    }

    private int crossings(int line) {
        int crossings = 0;
        for (int other = 0; other < graph.lineCount(); other++) {
            if (!graph.shareBox(line, other) && cross(line, other))
                crossings++;
        }
        return crossings;
    }

    private boolean cross(int line, int other) {
        return isLeftOf(line, graph.from(other)) != isLeftOf(line, graph.to(other))
                && isLeftOf(other, graph.from(line)) != isLeftOf(other, graph.to(line));
    }

    private boolean isLeftOf(int line, int box) {
        int from = graph.from(line);
        return dx(line) * (centers.y()[box] - centers.y()[from])
                > dy(line) * (centers.x()[box] - centers.x()[from]);
    }

    private double length(int line) {
        return Math.abs(dx(line)) + Math.abs(dy(line));
    }

    private double dx(int line) {
        return centers.x()[graph.to(line)] - centers.x()[graph.from(line)];
    }

    private double dy(int line) {
        return centers.y()[graph.to(line)] - centers.y()[graph.from(line)];
    }
}
