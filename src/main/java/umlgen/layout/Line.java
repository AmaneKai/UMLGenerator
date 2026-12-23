package umlgen.layout;

import lombok.*;

/**
 * A line to be drawn, with {@code above} higher than, or left of, {@code below} where possible.
 *
 * @param above id of a box
 * @param below id of a box
 * @param label size of the text on the middle of the line, or null
 * @param end   size of the text where the line meets {@code below}, or null
 */
public record Line(@NonNull String above, @NonNull String below, Size label, Size end) {
    boolean isLoop() {
        return above.equals(below);
    }
}
