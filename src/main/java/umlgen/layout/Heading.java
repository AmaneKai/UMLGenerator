package umlgen.layout;

import lombok.*;

/** The four ways a line can run. */
@RequiredArgsConstructor
@Getter
enum Heading {
    RIGHT(1, 0), LEFT(-1, 0), DOWN(0, 1), UP(0, -1);

    /** Grid steps to the right. */
    private final int dx;
    /** Grid steps down. */
    private final int dy;

    boolean isHorizontal() {
        return dy == 0;
    }

    Heading opposite() {
        return switch (this) {
            case RIGHT -> LEFT;
            case LEFT -> RIGHT;
            case DOWN -> UP;
            case UP -> DOWN;
        };
    }
}
