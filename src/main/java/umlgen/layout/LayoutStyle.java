package umlgen.layout;

public enum LayoutStyle {
    /** Tries both and keeps the better one. */
    AUTO,
    /** Rows or columns, following the direction of the arrows. */
    LAYERED,
    /** Classes push each other away and lines pull them together, so related ones form groups. */
    MAGNETIC,
    /** Magnetic, but lines that would cross another one are written inside the class instead. */
    NO_CROSSINGS
}
