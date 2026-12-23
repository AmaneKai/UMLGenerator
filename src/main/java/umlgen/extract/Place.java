package umlgen.extract;

import org.objectweb.asm.tree.*;

/**
 * Somewhere an object can come from or be kept. Classes are given by their name in class files,
 * such as {@code com/shop/Cart}.
 */
sealed interface Place {
    /** The class whose code or field this is. */
    String owner();

    /** An object made with {@code new} or a constructor reference. */
    record Created(String owner, String type, AbstractInsnNode at) implements Place {}

    record InField(String owner, String name) implements Place {}

    /** @param local number of the local variable that holds the parameter */
    record Parameter(String owner, String method, int local) implements Place {}

    record Returned(String owner, String method) implements Place {}

    /** An array, or what a call to the Java library returns. */
    record Result(String owner, AbstractInsnNode at) implements Place {}

    /** What the Java library passes to a lambda or method reference. */
    record LambdaInput(String owner, AbstractInsnNode at) implements Place {}
}
