package umlgen.model;

import lombok.*;

/** How many objects a field can refer to. */
@RequiredArgsConstructor
public enum Multiplicity {
    /** A plain field. Java does not say if it may be null, so this assumes it is always set. */
    ONE("1"),
    OPTIONAL("0..1"),
    MANY("0..*");

    private final String notation;

    @Override
    public String toString() {
        return notation;
    }
}
