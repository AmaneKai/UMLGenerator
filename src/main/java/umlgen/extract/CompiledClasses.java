package umlgen.extract;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

/** Finds where the compiled classes of a project are, without the tests of Gradle and Maven. */
@UtilityClass
public class CompiledClasses {
    private static final List<String> GRADLE_FILES = List.of("build.gradle", "build.gradle.kts",
            "settings.gradle", "settings.gradle.kts");
    private static final String MAVEN_FILE = "pom.xml";
    private static final String SOURCE_FILE = ".java";
    /** Works for any folder structure, and keeps the names of parameters. */
    private static final String JAVAC_COMMAND =
            "find . -name '*.java' -exec javac -parameters -d out {} +";
    /** Folders that hold no modules of the project itself. */
    private static final Set<String> SKIPPED =
            Set.of("build", "target", "src", "node_modules", "buildSrc");
    /** How deep modules may be nested inside the project folder. */
    private static final int MOST_LEVELS = 4;

    /**
     * @param given a project folder, a class directory, or a JAR, which is returned as it is
     * @throws IOException also if the project has not been compiled yet
     */
    public static List<Path> locate(Path given) throws IOException {
        if (!Files.isDirectory(given))
            return List.of(given);

        List<Path> found = inModules(given, MOST_LEVELS);
        if (!found.isEmpty())
            return found;
        if (isGradle(given))
            throw notCompiled(given, gradleCommand(given));
        if (isMaven(given))
            throw notCompiled(given, "mvn compile");

        List<Path> folders = ClassFolders.in(given);
        if (folders.isEmpty() && hasFile(given, SOURCE_FILE))
            throw notCompiled(given, JAVAC_COMMAND);

        return folders.isEmpty() ? List.of(given) : folders;
    }

    private static List<Path> inModules(Path folder, int levels) throws IOException {
        List<Path> found = new ArrayList<>(inModule(folder));
        if (levels == 0)
            return found;

        for (Path child : folders(folder)) {
            String name = child.getFileName().toString();
            if (name.startsWith(".") || SKIPPED.contains(name))
                continue;

            found.addAll(inModules(child, levels - 1));
        }

        return found;
    }

    /** Only from one build tool, since the other one may have left old classes behind. */
    private static List<Path> inModule(Path module) throws IOException {
        List<Path> gradle = new ArrayList<>();
        // One folder for each language, such as java and kotlin.
        for (Path language : folders(module.resolve("build").resolve("classes"))) {
            Path main = language.resolve("main");
            if (Files.isDirectory(main))
                gradle.add(main);
        }

        Path mavenFolder = module.resolve("target").resolve("classes");
        List<Path> maven = Files.isDirectory(mavenFolder) ? List.of(mavenFolder) : List.of();

        boolean prefersMaven = isMaven(module) && !isGradle(module);
        List<Path> preferred = prefersMaven ? maven : gradle;
        List<Path> other = prefersMaven ? gradle : maven;
        return preferred.isEmpty() ? other : preferred;
    }

    /** The folders inside, by name, or none if there is no such folder. */
    private static List<Path> folders(Path parent) throws IOException {
        if (!Files.isDirectory(parent) || !Files.isReadable(parent))
            return List.of();

        try (Stream<Path> children = Files.list(parent)) {
            // Links could lead back to a folder that is being searched.
            return children.filter(child -> Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS))
                    .sorted()
                    .toList();
        }
    }

    private static boolean hasFile(Path folder, String ending) throws IOException {
        boolean[] found = {false};
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(folder)) {
                    String name = dir.getFileName().toString();
                    if (name.startsWith(".") || name.equals("node_modules"))
                        return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile() && file.toString().endsWith(ending)) {
                    found[0] = true;
                    return FileVisitResult.TERMINATE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                return FileVisitResult.CONTINUE;
            }
        });
        return found[0];
    }

    private static boolean isGradle(Path folder) {
        return GRADLE_FILES.stream().anyMatch(name -> Files.exists(folder.resolve(name)));
    }

    private static boolean isMaven(Path folder) {
        return Files.exists(folder.resolve(MAVEN_FILE));
    }

    private static String gradleCommand(Path project) {
        return Files.exists(project.resolve("gradlew")) ? "./gradlew classes" : "gradle classes";
    }

    private static IOException notCompiled(Path project, String command) {
        return new IOException(project + " is not compiled yet. Run \"" + command
                + "\" in that folder first.");
    }
}
