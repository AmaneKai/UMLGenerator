package umlgen;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

import lombok.experimental.*;

/** Reads the paths given with {@code --classpath}. */
@UtilityClass
class Libraries {
    private static final String ALL_JARS = "*";
    private static final String JAR = ".jar";

    /**
     * Also accepts folders of JARs, with or without a star at the end.
     *
     * @throws IllegalArgumentException if a path does not exist
     */
    static List<Path> parse(String classpath) {
        return Arrays.stream(classpath.split(Pattern.quote(File.pathSeparator)))
                .filter(path -> !path.isEmpty())
                .flatMap(path -> expand(path).stream())
                .toList();
    }

    private static List<Path> expand(String given) {
        boolean isWildcard = given.equals(ALL_JARS)
                || given.endsWith("/" + ALL_JARS)
                || given.endsWith(File.separator + ALL_JARS);
        String path = isWildcard
                ? given.substring(0, given.length() - ALL_JARS.length()) : given;
        Path library = Path.of(path);
        if (!Files.exists(library))
            throw new IllegalArgumentException("library not found: " + given);
        if (!Files.isDirectory(library))
            return List.of(library);

        List<Path> found = new ArrayList<>(List.of(library));
        found.addAll(jarsIn(library));
        return found;
    }

    private static List<Path> jarsIn(Path folder) {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString()
                            .toLowerCase(Locale.ROOT).endsWith(JAR))
                    .sorted().toList();
        } catch (IOException e) {
            throw new IllegalArgumentException("cannot read the libraries in " + folder, e);
        }
    }
}
