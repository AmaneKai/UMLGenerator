package umlgen.extract;

import java.util.*;
import java.util.stream.*;

/**
 * Classes that work on the same fields: a class, its subclasses, and all classes nested in the
 * same files.
 */
class ClassFamily {
    private static final char NESTED = '$';

    private final Set<String> outermost;

    ClassFamily(Collection<String> members) {
        outermost = members.stream().map(ClassFamily::outermost).collect(Collectors.toSet());
    }

    boolean includes(String name) {
        return outermost.contains(outermost(name));
    }

    /** Whether two classes are the same or nested in the same outermost class. */
    static boolean areNested(String one, String other) {
        return outermost(one).equals(outermost(other));
    }

    private static String outermost(String name) {
        int start = name.lastIndexOf('/') + 1;
        // The name itself may start with this character.
        int end = name.indexOf(NESTED, start + 1);
        return end < 0 ? name : name.substring(0, end);
    }
}
