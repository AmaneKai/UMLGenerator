package umlgen.layout;

import java.util.*;

import lombok.*;

/**
 * Moves boxes like charged particles: every box pushes the others away, and every line pulls its
 * two boxes together. This is a force-directed layout, close to the one by Fruchterman and
 * Reingold.
 */
@RequiredArgsConstructor
class MagneticField {
    private static final int SETTLE_STEPS = 900;
    private static final double FIRST_MOVE = 300;
    private static final double LAST_MOVE = 2;
    private static final double COOLING = 1.5;
    /** A weak pull to the middle keeps unconnected classes from drifting off. */
    private static final double CENTER_PULL = 0.8;

    private static final int PULLING_STEPS = 1000;
    private static final int SEPARATE_STEPS = 6 * PULLING_STEPS;
    private static final double PULL_STRENGTH = 0.003;
    private static final double TOLERANCE = 0.01;

    private final BoxGraph graph;

    /** The combined push and pull on each box. */
    private record Forces(double[] x, double[] y) {}

    /** @param restDistance where push and pull cancel out */
    Centers settle(Random random, double restDistance) {
        int count = graph.boxCount();
        if (count == 0)
            return new Centers(new double[0], new double[0]);
        double spread = restDistance * Math.sqrt(count);
        double[] x = random.doubles(count, 0, spread).toArray();
        double[] y = random.doubles(count, 0, spread).toArray();
        Centers centers = new Centers(x, y);
        for (int step = 0; step < SETTLE_STEPS; step++) {
            // Big moves at first, then smaller and smaller ones, like something cooling down.
            double heat = Math.pow(1 - step / (double) SETTLE_STEPS, COOLING);
            move(centers, restDistance, FIRST_MOVE * heat + LAST_MOVE);
        }

        return centers;
    }

    private void move(Centers centers, double restDistance, double longestMove) {
        int count = graph.boxCount();
        Forces forces = new Forces(new double[count], new double[count]);
        for (int box = 0; box < count; box++) {
            for (int other = box + 1; other < count; other++) {
                double distance = distance(centers, box, other);
                push(centers, forces, box, other, distance,
                        restDistance * restDistance * (1 / distance));
            }
        }

        for (int line = 0; line < graph.lineCount(); line++) {
            if (graph.isLoop(line)) continue;
            double distance = distance(centers, graph.from(line), graph.to(line));
            double pull = -1 / restDistance * (distance * distance);
            push(centers, forces, graph.from(line), graph.to(line), distance, pull);
        }

        apply(centers, forces, longestMove);
    }

    private static double distance(Centers centers, int box, int other) {
        double dx = centers.x()[box] - centers.x()[other];
        double dy = centers.y()[box] - centers.y()[other];
        // Never 0, since boxes in the same place still need a finite force.
        return Math.max(1, length(dx, dy));
    }

    /** Much faster than Math.hypot, which is careful about sizes that no page has. */
    private static double length(double dx, double dy) {
        return Math.sqrt(dx * dx + dy * dy);
    }

    /** Pushes two boxes apart, or pulls them together if the force is negative. */
    private static void push(Centers centers, Forces forces, int box, int other,
                             double distance, double force) {
        double forceX = (centers.x()[box] - centers.x()[other]) / distance * force;
        double forceY = (centers.y()[box] - centers.y()[other]) / distance * force;
        forces.x()[box] += forceX;
        forces.y()[box] += forceY;
        forces.x()[other] -= forceX;
        forces.y()[other] -= forceY;
    }

    private static void apply(Centers centers, Forces forces, double longestMove) {
        double middleX = Arrays.stream(centers.x()).average().orElse(0);
        double middleY = Arrays.stream(centers.y()).average().orElse(0);

        for (int box = 0; box < centers.x().length; box++) {
            double forceX = forces.x()[box] - (centers.x()[box] - middleX) * CENTER_PULL;
            double forceY = forces.y()[box] - (centers.y()[box] - middleY) * CENTER_PULL;
            double force = Math.max(1, length(forceX, forceY));
            centers.x()[box] += forceX / force * Math.min(force, longestMove);
            centers.y()[box] += forceY / force * Math.min(force, longestMove);
        }
    }

    /**
     * Pushes overlapping boxes apart, while the lines still pull a little to close the holes that
     * leaves.
     *
     * @return new centers, at least the gap apart
     */
    Centers separate(Centers start, int gap) {
        Centers centers = start.copy();
        for (int step = 0; step < SEPARATE_STEPS; step++) {
            double pull = Math.max(0, PULL_STRENGTH * (1 - step / (double) PULLING_STEPS));
            if (pull > 0)
                pullLines(centers, pull);

            boolean hasMoved = pushOverlapsApart(centers, gap);
            if (!hasMoved && pull == 0)
                break;
        }

        return centers;
    }

    private void pullLines(Centers centers, double pull) {
        double[] x = centers.x();
        double[] y = centers.y();
        for (int line = 0; line < graph.lineCount(); line++) {
            int from = graph.from(line);
            int to = graph.to(line);
            double dx = (x[to] - x[from]) * pull;
            double dy = (y[to] - y[from]) * pull;
            x[from] += dx;
            y[from] += dy;
            x[to] -= dx;
            y[to] -= dy;
        }
    }

    private boolean pushOverlapsApart(Centers centers, int gap) {
        boolean hasMoved = false;
        for (int box = 0; box < graph.boxCount(); box++) {
            for (int other = box + 1; other < graph.boxCount(); other++) {
                hasMoved |= pushApart(centers, box, other, gap);
            }
        }
        return hasMoved;
    }

    private boolean pushApart(Centers centers, int box, int other, int gap) {
        double overlapX = (graph.width(box) + graph.width(other)) / 2 + gap
                - Math.abs(centers.x()[box] - centers.x()[other]);
        double overlapY = (graph.height(box) + graph.height(other)) / 2 + gap
                - Math.abs(centers.y()[box] - centers.y()[other]);
        if (overlapX <= TOLERANCE || overlapY <= TOLERANCE)
            return false;

        // The shorter way out disturbs the rest the least.
        boolean sideways = overlapX < overlapY;
        double[] axis = sideways ? centers.x() : centers.y();
        double distance = (sideways ? overlapX : overlapY) / 2 + TOLERANCE;
        double shift = axis[box] < axis[other] ? -distance : distance;
        axis[box] += shift;
        axis[other] -= shift;
        return true;
    }
}
