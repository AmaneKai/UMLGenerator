package umlgen.layout;

/** Which lines choose their route first when not all of them fit, most important first. */
public enum LinePriority {
    /** Only left out if nothing else can be. */
    ESSENTIAL,
    /** Left out before the essential ones, but only if no line below can be. */
    MAJOR,
    IMPORTANT,
    OPTIONAL
}
