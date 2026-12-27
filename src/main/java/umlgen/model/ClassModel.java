package umlgen.model;

import java.util.*;

import lombok.*;

/**
 * One class as it appears in a diagram, independent of any output format.
 *
 * @param name       display name, including type parameters
 * @param stereotype null for a plain class
 */
public record ClassModel(@NonNull ClassId id, @NonNull String name, Stereotype stereotype,
                         boolean isAbstract, @NonNull List<Member> fields,
                         @NonNull List<Member> operations) {
    public ClassModel {
        if (name.isBlank())
            throw new IllegalArgumentException("a class needs a display name");
        if (stereotype != null && isAbstract)
            throw new IllegalArgumentException(stereotype + " cannot be abstract");
        fields = List.copyOf(fields);
        operations = List.copyOf(operations);
    }

    public ClassModel withoutMethods() {
        return new ClassModel(id, name, stereotype, isAbstract, fields, List.of());
    }

    /**
     * @param text the member without its visibility, such as {@code name: String}
     */
    public record Member(@NonNull Visibility visibility, boolean isStatic, boolean isAbstract,
                         boolean isReadOnly, @NonNull String text) {
        public Member {
            if (text.isBlank())
                throw new IllegalArgumentException("a member needs text");
            if (isStatic && isAbstract)
                throw new IllegalArgumentException("a member cannot be both static and abstract");
            if (isAbstract && isReadOnly)
                throw new IllegalArgumentException("a member cannot be both abstract and read-only");
            if (isAbstract && visibility == Visibility.PRIVATE)
                throw new IllegalArgumentException("an abstract member cannot be private");
        }
    }
}
