package umlgen.layout;

import lombok.*;

/** Which lines choose their route first when not all of them fit, most important first. */
@RequiredArgsConstructor
public enum LinePriority {
    /** Only left out if nothing else can be. */
    ESSENTIAL(5),
    /** Left out before the essential ones, but only if no line below can be. */
    MAJOR(5),
    IMPORTANT(2),
    OPTIONAL(1);

    /** How bad it is to leave out such a line, compared to the others. */
    @Getter(AccessLevel.PACKAGE)
    private final int cost;
}
