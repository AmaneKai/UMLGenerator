package umlgen.model;

import lombok.*;

/**
 * Tells classes apart, unlike a display name, which two classes in different packages may share.
 *
 * @param value fully qualified name
 */
public record ClassId(@NonNull String value) implements Comparable<ClassId> {
    public ClassId {
        if (value.isBlank())
            throw new IllegalArgumentException("a class needs a name");
    }

    public static ClassId of(@NonNull Class<?> source) {
        return new ClassId(source.getName());
    }

    @Override
    public int compareTo(ClassId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
