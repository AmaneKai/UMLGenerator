package umlgen.layout;

import lombok.*;

/**
 * A line to be drawn between two boxes.
 *
 * @param from  id of a box
 * @param to    id of a box
 * @param label size of the text on the middle of the line, or null
 * @param end   size of the text where the line meets {@code to}, or null
 */
public record Line(@NonNull String from, @NonNull String to, Size label, Size end) {
    boolean isLoop() {
        return from.equals(to);
    }
}
