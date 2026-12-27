package umlgen.model;

import lombok.*;

/**
 * Tells classes apart, unlike a display name, which two classes in different packages may share.
 *
 * @param value JVM binary name (as returned by {@link Class#getName()})
 */
public record ClassId(@NonNull String value) implements Comparable<ClassId> {
    public ClassId {
        if (value.isBlank())
            throw new IllegalArgumentException("a class needs a name");
    }

    public static ClassId of(@NonNull Class<?> source) {
        if (source.isArray() || source.isPrimitive())
            throw new IllegalArgumentException("not a class: " + source.getName());
        return new ClassId(source.getName());
    }

    @Override
    public int compareTo(@NonNull ClassId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
