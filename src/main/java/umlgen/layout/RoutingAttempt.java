package umlgen.layout;

import java.util.*;

/**
 * A layout that may not have all its lines.
 *
 * @param layout  the route of a line that did not fit is null
 * @param missing numbers of the lines that did not fit, least important and longest last
 */
public record RoutingAttempt(Layout layout, List<Integer> missing) {
    public boolean isComplete() {
        return missing.isEmpty();
    }
}
