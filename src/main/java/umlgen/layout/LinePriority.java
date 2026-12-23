package umlgen.layout;

/** Which lines choose their route first when not all of them fit, most important first. */
public enum LinePriority {
    /** Together these keep all related boxes connected. */
    CONNECTING,
    IMPORTANT,
    OPTIONAL
}
