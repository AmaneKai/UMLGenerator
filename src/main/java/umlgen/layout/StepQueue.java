package umlgen.layout;

import java.util.*;

/**
 * The steps a search still has to continue, with the lowest estimate first. Works like
 * {@link PriorityQueue}, also for equal estimates, but without an object for each step.
 */
class StepQueue {
    private static final int FIRST_CAPACITY = 1024;

    /** The cost so far plus the least it can still take. */
    private int[] estimates = new int[FIRST_CAPACITY];
    private int[] states = new int[FIRST_CAPACITY];
    private int[] costs = new int[FIRST_CAPACITY];
    private int size = 0;

    boolean isEmpty() {
        return size == 0;
    }

    void clear() {
        size = 0;
    }

    void add(int estimate, int state, int cost) {
        if (size == states.length)
            grow();

        int place = size++;
        while (place > 0) {
            int parent = (place - 1) / 2;
            if (estimate >= estimates[parent])
                break;

            move(parent, place);
            place = parent;
        }
        put(place, estimate, state, cost);
    }

    int firstState() {
        return states[0];
    }

    int firstCost() {
        return costs[0];
    }

    /** Must not be empty. */
    void removeFirst() {
        size--;
        int estimate = estimates[size];
        int place = 0;
        while (place < size / 2) {
            int child = 2 * place + 1;
            if (child + 1 < size && estimates[child] > estimates[child + 1])
                child++;
            if (estimate <= estimates[child])
                break;

            move(child, place);
            place = child;
        }
        put(place, estimate, states[size], costs[size]);
    }

    private void move(int from, int to) {
        put(to, estimates[from], states[from], costs[from]);
    }

    private void put(int place, int estimate, int state, int cost) {
        estimates[place] = estimate;
        states[place] = state;
        costs[place] = cost;
    }

    private void grow() {
        int capacity = Math.multiplyExact(size, 2);
        estimates = Arrays.copyOf(estimates, capacity);
        states = Arrays.copyOf(states, capacity);
        costs = Arrays.copyOf(costs, capacity);
    }
}
