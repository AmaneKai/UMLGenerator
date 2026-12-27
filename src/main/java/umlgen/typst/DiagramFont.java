package umlgen.typst;

import java.awt.*;
import java.awt.font.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

import lombok.*;

/**
 * The styles of Inter, the font diagrams use. It is bundled so that text can be measured before
 * Typst draws it.
 */
@RequiredArgsConstructor
public enum DiagramFont {
    REGULAR("Inter-Regular.ttf"),
    ITALIC("Inter-Italic.ttf"),
    BOLD("Inter-SemiBold.ttf"),
    BOLD_ITALIC("Inter-SemiBoldItalic.ttf");

    /** Text is measured large and scaled down, which avoids rounding. */
    private static final float MEASURED_SIZE = 100;
    private static final String DIRECTORY = "/umlgen/fonts/";
    private static final FontRenderContext EXACT = new FontRenderContext(null, true, true);

    private final String file;
    @Getter(value = AccessLevel.PRIVATE, lazy = true)
    private final Font font = load();

    /** The width of the text in points. */
    double width(String text, double size) {
        long unknown = text.codePoints().filter(symbol -> !getFont().canDisplay(symbol)).count();
        String known = text.codePoints().filter(getFont()::canDisplay)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        double knownWidth = getFont().getStringBounds(known, EXACT).getWidth()
                * size / MEASURED_SIZE;
        // Another font will draw the unknown ones, so this assumes the widest they usually are.
        return unknown * size + knownWidth;
    }

    /** Writes the font files to a directory, for Typst to use. */
    public static void copyTo(@NonNull Path directory) throws IOException {
        for (DiagramFont style : values()) {
            try (InputStream in = style.open()) {
                Path target = directory.resolve(style.file);
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private Font load() {
        try (InputStream in = open()) {
            return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(MEASURED_SIZE);
        } catch (IOException | FontFormatException e) {
            throw new IllegalStateException("could not load " + file, e);
        }
    }

    private InputStream open() {
        InputStream found = DiagramFont.class.getResourceAsStream(DIRECTORY + file);
        return Objects.requireNonNull(found, file);
    }
}
