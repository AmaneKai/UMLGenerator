package umlgen.typst;

import lombok.*;

/** Shades of a diagram, as Typst colors. */
@RequiredArgsConstructor
@Getter
public enum Theme {
    LIGHT("white", "white", "black", "luma(200)"),
    /** Boxes are slightly lighter than the page, so they stand out from the lines around them. */
    DARK("luma(18)", "luma(32)", "luma(230)", "luma(75)");

    private final String page;
    private final String box;
    private final String ink;
    private final String divider;
}
