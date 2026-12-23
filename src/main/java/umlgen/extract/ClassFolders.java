package umlgen.extract;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import org.objectweb.asm.*;

/**
 * Finds the folders that classes have to be loaded from, wherever an editor or javac put them. For
 * the class {@code shop.Cart} in {@code out/production/app/shop/Cart.class} that is
 * {@code out/production/app}.
 */
@UtilityClass
class ClassFolders {
    private static final String CLASS_FILE = ".class";
    /** Where IntelliJ puts compiled tests. */
    private static final Path INTELLIJ_TESTS = Path.of("out", "test");
    /** Holds copies of classes for other Java versions. */
    private static final Path OTHER_VERSIONS = Path.of("META-INF");

    /** Sorted, and empty if there are no readable classes. */
    static List<Path> in(Path folder) throws IOException {
        List<Path> classFiles;
        try (Stream<Path> files = Files.walk(folder)) {
            classFiles = files.filter(file -> file.toString().endsWith(CLASS_FILE))
                    .filter(Files::isRegularFile)
                    .filter(file -> !isLeftOut(folder.relativize(file)))
                    .toList();
        }

        Set<Path> found = new TreeSet<>();
        for (Path file : classFiles)
            rootOf(file).ifPresent(found::add);
        return List.copyOf(found);
    }

    private static boolean isLeftOut(Path inside) {
        return inside.startsWith(INTELLIJ_TESTS) || inside.startsWith(OTHER_VERSIONS);
    }

    private static Optional<Path> rootOf(Path file) throws IOException {
        Optional<Path> expected = nameIn(file).map(name -> Path.of(name + CLASS_FILE));
        Path full = file.toAbsolutePath().normalize();
        if (expected.isEmpty() || !full.endsWith(expected.get()))
            return Optional.empty();

        Path root = full;
        for (int i = 0; i < expected.get().getNameCount(); i++)
            root = root.getParent();
        return Optional.of(root);
    }

    /** The name of the class with its package, such as {@code shop/Cart}. */
    private static Optional<String> nameIn(Path file) throws IOException {
        try {
            return Optional.of(new ClassReader(Files.readAllBytes(file)).getClassName());
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            return Optional.empty(); // Not a class file, or a broken one.
        }
    }
}
