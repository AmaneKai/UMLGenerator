package umlgen.extract;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;
import java.util.zip.*;

import lombok.experimental.*;

/** Finds the classes in compiled class directories and JARs, without running any of their code. */
@UtilityClass
public class ClassResolver {
    private static final String CLASS_FILE = ".class";

    /**
     * @param roots     class directories or JARs to scan
     * @param libraries extra class directories or JARs the scanned classes depend on
     * @param isWanted  tells by its full name whether a class should be loaded
     * @param skipped   where to add the classes that cannot be loaded
     */
    public static List<Class<?>> resolve(List<Path> roots, List<Path> libraries,
                                         Predicate<String> isWanted, SkippedClasses skipped)
            throws IOException {
        // Left open on purpose: reflection loads referenced classes lazily.
        ClassLoader loader = new URLClassLoader(urls(roots, libraries),
                ClassLoader.getPlatformClassLoader());

        List<Class<?>> classes = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Path root : roots) {
            for (String name : classNames(root)) {
                if (!isWanted.test(name))
                    continue;

                if (seen.add(name))
                    load(name, loader, skipped).ifPresent(classes::add);
                else
                    skipped.addRepeated(name);
            }
        }

        return classes;
    }

    private static URL[] urls(List<Path> roots, List<Path> libraries) throws MalformedURLException {
        List<URL> urls = new ArrayList<>();
        for (Path root : roots) {
            urls.add(root.toUri().toURL());
        }

        for (Path library : libraries) {
            urls.add(library.toUri().toURL());
        }

        return urls.toArray(URL[]::new);
    }

    /** Empty for classes without a name in the source code, and those that cannot be loaded. */
    private static Optional<Class<?>> load(String name, ClassLoader loader,
                                           SkippedClasses skipped) {
        try {
            // false = do not run static initializers
            Class<?> found = Class.forName(name, false, loader);
            boolean isUnnamed = found.isAnonymousClass() || found.isLocalClass()
                    || found.isSynthetic();
            return isUnnamed ? Optional.empty() : Optional.of(found);
        } catch (ClassNotFoundException | LinkageError e) {
            skipped.add(name, e);
            return Optional.empty();
        }
    }

    private static List<String> classNames(Path root) throws IOException {
        if (Files.isDirectory(root))
            return classNamesUnder(root);

        try (FileSystem jar = FileSystems.newFileSystem(root)) {
            return classNamesUnder(jar.getPath("/"));
        } catch (ProviderNotFoundException | ZipException e) {
            throw new IOException(root + " is not a readable JAR. Give a project folder, a folder"
                    + " with compiled classes, or a JAR.", e);
        }
    }

    private static List<String> classNamesUnder(Path directory) throws IOException {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.map(file -> directory.relativize(file).toString())
                    .filter(ClassResolver::isClassFile)
                    .map(ClassResolver::className)
                    .sorted()
                    .toList();
        }
    }

    private static boolean isClassFile(String file) {
        return file.endsWith(CLASS_FILE) && !file.startsWith("META-INF")
                && !file.endsWith("module-info.class") && !file.endsWith("package-info.class");
    }

    private static String className(String file) {
        return file.substring(0, file.length() - CLASS_FILE.length())
                .replace('/', '.').replace('\\', '.');
    }
}
