package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.*;
import java.util.*;

import org.junit.jupiter.api.*;

class TypeNamesTest {
    @SuppressWarnings("unused")
    static class Holder<T extends Number & Comparable<T>> {
        List<?> unbounded;
        List<? extends Number> upper;
        List<? super Integer> lower;
        int[][] matrix;
        List<T>[] genericArray;
    }

    @Test
    void formatsWildcardsArraysAndMultiBoundTypeParameters() throws NoSuchFieldException {
        assertEquals("<T extends Number & Comparable<T>>",
                TypeNames.declaredParameters(Holder.class));
        assertEquals("List<?>", fieldType("unbounded"));
        assertEquals("List<? extends Number>", fieldType("upper"));
        assertEquals("List<? super Integer>", fieldType("lower"));
        assertEquals("int[][]", fieldType("matrix"));
        assertEquals("List<T>[]", fieldType("genericArray"));
    }

    private static String fieldType(String name) throws NoSuchFieldException {
        return TypeNames.of(Holder.class.getDeclaredField(name).getGenericType());
    }
}
