package umlgen.layout;

/** Decides when an attempt can no longer become the best one, to save the time to finish it. */
@FunctionalInterface
interface GiveUpRule {
    /**
     * @param missingCost how bad it is that some lines did not fit so far
     * @param leastLength the page size plus the length of all lines, which will not get less
     */
    boolean isHopeless(int missingCost, double leastLength);
}
