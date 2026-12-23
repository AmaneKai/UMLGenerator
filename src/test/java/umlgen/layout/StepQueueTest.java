package umlgen.layout;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class StepQueueTest {
    private static final int STEPS = 20_000;
    /** Few different ones, so that many are equal. */
    private static final int ESTIMATES = 50;

    private record Step(int estimate, int state) {}

    /** The same order also for equal estimates, since that decides which path a line takes. */
    @Test
    void worksLikeThePriorityQueueOfJava() {
        Random random = new Random(1);
        StepQueue queue = new StepQueue();
        PriorityQueue<Step> expected =
                new PriorityQueue<>(Comparator.comparingInt(Step::estimate));

        for (int state = 0; state < STEPS; state++) {
            int estimate = random.nextInt(ESTIMATES);
            queue.add(estimate, state, -state);
            expected.add(new Step(estimate, state));
            if (random.nextInt(3) == 0)
                removeFromBoth(queue, expected);
        }
        while (!expected.isEmpty())
            removeFromBoth(queue, expected);

        assertTrue(queue.isEmpty());
    }

    private static void removeFromBoth(StepQueue queue, PriorityQueue<Step> expected) {
        int state = expected.remove().state();
        assertEquals(state, queue.firstState());
        assertEquals(-state, queue.firstCost());
        queue.removeFirst();
    }
}
