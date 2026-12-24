package umlgen.layout;

import lombok.*;

/**
 * A line to be drawn between two boxes.
 *
 * @param from  id of a box
 * @param to    id of a box
 * @param label size of the text on the middle of the line, or null
 * @param end   size of the text where the line meets {@code to}, or null
 * @param trunk lines with the same one mean the same at the box they lead to, so they may join
 *              and share one end there. Null for a line that stays alone
 */
public record Line(@NonNull String from, @NonNull String to, Size label, Size end, String trunk) {
    public Line(String from, String to, Size label, Size end) {
        this(from, to, label, end, null);
    }

    boolean isLoop() {
        return from.equals(to);
    }
}
