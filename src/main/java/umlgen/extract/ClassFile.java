package umlgen.extract;

import java.io.*;
import java.util.*;

import lombok.experimental.*;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Reads the code in class files. */
@UtilityClass
class ClassFile {
    /** Marks the name of a class in a class file. */
    private static final int CLASS_ITEM = 7;

    /**
     * The class, followed by the anonymous and local classes in its methods. Those are not in the
     * diagram themselves, so what they do counts as done by the class around them.
     *
     * @return nothing if the class cannot be read, which only gives a warning
     */
    static List<ClassNode> readWithLocal(Class<?> source) {
        List<ClassNode> found = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        read(source, source.getName().replace('.', '/')).ifPresent(root -> {
            seen.add(root.name);
            found.add(root);
        });
        // Grows while it is read, since local classes can have local classes too.
        for (int i = 0; i < found.size(); i++) {
            ClassNode around = found.get(i);
            around.innerClasses.stream()
                    .filter(inner -> inner.outerName == null && !seen.contains(inner.name))
                    .flatMap(inner -> read(source, inner.name).stream())
                    // Also lists those further in or out, but each is directly in only one.
                    .filter(inner -> around.name.equals(inner.outerClass))
                    // The compiler puts the enums of every switch in one class.
                    .filter(inner -> (inner.access & Opcodes.ACC_SYNTHETIC) == 0)
                    .toList().forEach(inner -> {
                        if (seen.add(inner.name))
                            found.add(inner);
                    });
        }

        return found;
    }

    /**
     * The classes a class file lists by name. Java copies constants such as {@code Config.URL}
     * into the class that uses them, and then this list is all that is left of Config.
     */
    static Set<String> listed(Class<?> source) {
        return listed(source, source.getName().replace('.', '/'));
    }

    static Set<String> listed(Class<?> source, String name) {
        Set<String> found = new HashSet<>();
        try (InputStream in = source.getResourceAsStream("/" + name + ".class")) {
            if (in == null)
                return found;

            ClassReader reader = new ClassReader(in);
            char[] buffer = new char[reader.getMaxStringLength()];
            for (int i = 1; i < reader.getItemCount(); i++) {
                int item = reader.getItem(i);
                // Long numbers take two places, of which the second one is empty.
                if (item > 0 && reader.readByte(item - 1) == CLASS_ITEM)
                    found.add(reader.readUTF8(item, buffer));
            }
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException
                | NegativeArraySizeException e) {
            return found; // Reading the code already gives a warning.
        }
        return found;
    }

    /**
     * @param source a class from the same directory or JAR
     * @param name   the name in class files, such as {@code com/shop/Cart}
     */
    private static Optional<ClassNode> read(Class<?> source, String name) {
        try (InputStream in = source.getResourceAsStream("/" + name + ".class")) {
            if (in == null)
                return Optional.empty();

            ClassNode found = new ClassNode();
            // The debug information has the full types of local variables, such as List<Order>.
            new ClassReader(in).accept(found, ClassReader.SKIP_FRAMES);
            return Optional.of(found);
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException
                | NegativeArraySizeException e) {
            System.err.println("warning: could not read " + name + " (" + e + ")");
            return Optional.empty();
        }
    }
}
