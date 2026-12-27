package umlgen.extract;

import java.lang.reflect.*;
import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

/** Short, readable names for reflected types. */
@UtilityClass
public class TypeNames {
    /** The name of a type where it is used. Type variables appear without their bounds. */
    public static String of(Type type) {
        if (type instanceof Class<?> plain)
            return plain.isArray() ? of(plain.getComponentType()) + "[]" : plain.getSimpleName();
        if (type instanceof ParameterizedType generic) {
            // Such as Node, inside of class MyList<T>.
            if (generic.getActualTypeArguments().length == 0)
                return of(generic.getRawType());

            String arguments = join(generic.getActualTypeArguments(), ", ");
            return of(generic.getRawType()) + "<" + arguments + ">";
        }
        if (type instanceof WildcardType wildcard)
            return of(wildcard);
        if (type instanceof GenericArrayType array)
            return of(array.getGenericComponentType()) + "[]";

        return type.getTypeName();
    }

    private static String of(WildcardType wildcard) {
        if (wildcard.getLowerBounds().length > 0)
            return "? super " + of(wildcard.getLowerBounds()[0]);
        if (wildcard.getUpperBounds().length == 0)
            return "?";

        Type upper = wildcard.getUpperBounds()[0];
        return upper == Object.class ? "?" : "? extends " + of(upper);
    }

    /** The type parameters where they are declared, such as {@code <T extends Number>}, or "". */
    static String declaredParameters(GenericDeclaration declaration) {
        TypeVariable<?>[] parameters = declaration.getTypeParameters();
        if (parameters.length == 0)
            return "";

        return Arrays.stream(parameters)
                .map(TypeNames::declaration)
                .collect(Collectors.joining(", ", "<", ">"));
    }

    public static String join(Type[] types, String separator) {
        return Arrays.stream(types).map(TypeNames::of).collect(Collectors.joining(separator));
    }

    private static String declaration(TypeVariable<?> parameter) {
        Type[] bounds = parameter.getBounds();
        if (bounds.length == 1 && bounds[0] == Object.class)
            return parameter.getName();

        return parameter.getName() + " extends " + join(bounds, " & ");
    }
}
