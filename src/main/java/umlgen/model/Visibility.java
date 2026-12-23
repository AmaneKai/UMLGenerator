package umlgen.model;

import java.lang.reflect.*;

import lombok.*;

@RequiredArgsConstructor
public enum Visibility {
    PUBLIC('+'), PROTECTED('#'), PACKAGE('~'), PRIVATE('-');

    /** The UML symbol. */
    private final char symbol;

    public static Visibility of(int modifiers) {
        if (Modifier.isPublic(modifiers))
            return PUBLIC;
        if (Modifier.isProtected(modifiers))
            return PROTECTED;
        if (Modifier.isPrivate(modifiers))
            return PRIVATE;

        return PACKAGE;
    }

    @Override
    public String toString() {
        return String.valueOf(symbol);
    }
}
