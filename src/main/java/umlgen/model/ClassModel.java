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
                         boolean isAbstract, List<Member> fields,
                         List<Member> operations) {
    public ClassModel {
        fields = List.copyOf(fields);
        operations = List.copyOf(operations);
    }

    public ClassModel withoutMethods() {
        return new ClassModel(id, name, stereotype, isAbstract, fields, List.of());
    }

    /**
     * @param text the member without its visibility, such as {@code name: String}
     */
    public record Member(Visibility visibility, boolean isStatic, boolean isAbstract,
                         boolean isReadOnly, String text) {}
}
