package umlgen.model;

import java.util.*;

public enum Stereotype {
    INTERFACE, ANNOTATION, ENUM, RECORD;

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
