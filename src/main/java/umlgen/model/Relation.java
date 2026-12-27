package umlgen.model;

import lombok.*;

/**
 * A relationship between two classes.
 *
 * @param from  the subclass, implementing class, or class that holds or uses the other
 * @param multiplicity how many of the {@code to} class a field of {@code from} holds, or null if
 *                     the kind does not hold any
 */
public record Relation(@NonNull Kind kind, @NonNull ClassId from, @NonNull ClassId to,
                       Multiplicity multiplicity) {
    public Relation {
        if (kind.holdsOther() != (multiplicity != null))
            throw new IllegalArgumentException(kind + " cannot have multiplicity " + multiplicity);
        if (kind.isToParent() && from.equals(to))
            throw new IllegalArgumentException(from + " cannot have " + kind + " to itself");
    }

    public enum Kind {
        INHERITANCE, IMPLEMENTATION,
        /** Holds one of the other class, without being seen to create it. */
        ASSOCIATION,
        /** Holds many of the other class, without being seen to create them. */
        AGGREGATION,
        /** Holds one or many of the other class, which are created for it. */
        COMPOSITION,
        /** Uses the other class in a method, without holding it in a field. */
        DEPENDENCY;

        public boolean isToParent() {
            return this == INHERITANCE || this == IMPLEMENTATION;
        }

        /** Whether the one class has the other in a field, so that it matters how many. */
        public boolean holdsOther() {
            return this == ASSOCIATION || this == AGGREGATION || this == COMPOSITION;
        }
    }
}
