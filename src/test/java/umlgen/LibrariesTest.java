package umlgen;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

class LibrariesTest {
    @TempDir
    private Path dir;

    @Test
    void expandsFoldersAndWildcardsAndIgnoresNonJarEntries() throws IOException {
        Path libs = Files.createDirectories(dir.resolve("libs"));
        Path a = Files.createFile(libs.resolve("a.jar"));
        Path b = Files.createFile(libs.resolve("B.JAR"));
        Files.createFile(libs.resolve("readme.txt"));
        Files.createDirectories(libs.resolve("fake.jar"));

        List<Path> fromFolder = Libraries.parse(libs.toString());
        assertEquals(List.of(libs, b, a), fromFolder);

        List<Path> fromWildcard = Libraries.parse(libs + File.separator + "*");
        assertEquals(List.of(libs, b, a), fromWildcard);

        List<Path> singleJar = Libraries.parse(a + File.pathSeparator + b);
        assertEquals(List.of(a, b), singleJar);
    }

    @Test
    void rejectsMissingAndPartialWildcardPaths() throws IOException {
        Path libs = Files.createDirectories(dir.resolve("libs"));
        assertThrows(IllegalArgumentException.class,
                () -> Libraries.parse(dir.resolve("missing").toString()));
        assertThrows(IllegalArgumentException.class,
                () -> Libraries.parse(libs + "*"));
    }
}
