package umlgen.extract;

import java.io.*;
import java.util.*;

import lombok.experimental.*;

import org.objectweb.asm.*;

/** Opens class files. */
@UtilityClass
class ClassFile {
    static Optional<ClassReader> read(Class<?> source) {
        return read(source, source.getName().replace('.', '/'));
    }

    /**
     * Empty if it cannot be read, which only gives a warning.
     *
     * @param source a class from the same directory or JAR
     * @param name   the name in class files, such as {@code com/shop/Cart}
     */
    static Optional<ClassReader> read(Class<?> source, String name) {
        String file = "/" + name + ".class";
        try (InputStream in = source.getResourceAsStream(file)) {
            return in == null ? Optional.empty() : Optional.of(new ClassReader(in));
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("warning: could not read " + name + " (" + e + ")");
            return Optional.empty();
        }
    }
}
