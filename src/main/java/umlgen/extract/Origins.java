package umlgen.extract;

import java.util.*;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.analysis.*;

/** A value on the stack or in a variable, and where it may come from. */
record Origins(Set<Place> places, int size) implements Value {
    static Origins of(Place... places) {
        return new Origins(Set.of(places), 1);
    }

    static Origins unknown(int size) {
        return new Origins(Set.of(), size);
    }

    /** Only objects are followed, not numbers and the like. */
    static boolean isObject(Type type) {
        return type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY;
    }

    @Override
    public int getSize() {
        return size;
    }
}
