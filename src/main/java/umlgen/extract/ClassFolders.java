package umlgen.extract;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;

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
    /** Holds copies of classes for other Java versions. */
    private static final String OTHER_VERSIONS = "META-INF";
    private static final Set<String> SKIPPED_DIRS = Set.of("META-INF", "node_modules", ".git");

    /** Sorted, and empty if there are no readable classes. */
    static List<Path> in(Path folder) throws IOException {
        Path base = folder.toAbsolutePath().normalize();
        Set<Path> found = new TreeSet<>();
        Files.walkFileTree(base, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(base) && isLeftOut(base.relativize(dir)))
                    return FileVisitResult.SKIP_SUBTREE;
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                    throws IOException {
                if (attrs.isRegularFile() && file.toString().endsWith(CLASS_FILE))
                    rootOf(file).ifPresent(found::add);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                return FileVisitResult.CONTINUE;
            }
        });
        return List.copyOf(found);
    }

    private static boolean isLeftOut(Path inside) {
        String previous = null;
        for (Path part : inside) {
            String name = part.toString();
            if (SKIPPED_DIRS.contains(name) || name.equals(OTHER_VERSIONS))
                return true;
            // Where IntelliJ puts compiled tests (at root or inside a submodule).
            if ("out".equals(previous) && "test".equals(name))
                return true;
            previous = name;
        }
        return false;
    }

    private static Optional<Path> rootOf(Path file) throws IOException {
        Optional<String> rawName = nameIn(file);
        if (rawName.isEmpty())
            return Optional.empty();
        Optional<Path> expected = safeRelativePath(rawName.get());
        if (expected.isEmpty())
            return Optional.empty();

        Path full = file.toAbsolutePath().normalize();
        if (!full.endsWith(expected.get()))
            return Optional.empty();

        Path root = full;
        for (int i = 0; i < expected.get().getNameCount(); i++)
            root = root.getParent();
        if (root == null || root.getParent() == null)
            return Optional.empty();
        return Optional.of(root);
    }

    private static Optional<Path> safeRelativePath(String name) {
        if (name.isBlank() || name.startsWith("/") || name.startsWith("\\"))
            return Optional.empty();
        try {
            Path path = Path.of(name + CLASS_FILE);
            if (path.isAbsolute())
                return Optional.empty();
            for (Path part : path) {
                if (part.toString().equals("..") || part.toString().equals("."))
                    return Optional.empty();
            }
            return Optional.of(path);
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    /** The name of the class with its package, such as {@code shop/Cart}. */
    private static Optional<String> nameIn(Path file) throws IOException {
        try {
            return Optional.of(new ClassReader(Files.readAllBytes(file)).getClassName());
        } catch (IllegalArgumentException | IndexOutOfBoundsException
                | NegativeArraySizeException e) {
            return Optional.empty(); // Not a class file, or a broken one.
        }
    }
}
