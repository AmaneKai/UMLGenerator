package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

import umlgen.sample.*;

class ClassResolverTest {
    @TempDir
    private Path dir;

    @Test
    void readsClassesFromJarsAndExcludesMetaInfAndDirectoriesNamedDotClass() throws IOException {
        Path jar = dir.resolve("sample.jar");
        String entryName = CustomerName.class.getName().replace('.', '/') + ".class";
        byte[] bytes;
        try (InputStream in = CustomerName.class.getResourceAsStream("/" + entryName)) {
            bytes = Objects.requireNonNull(in).readAllBytes();
        }
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(entryName));
            out.write(bytes);
            out.closeEntry();

            out.putNextEntry(new JarEntry("META-INF/versions/17/" + entryName));
            out.write(bytes);
            out.closeEntry();

            out.putNextEntry(new JarEntry("module-info.class"));
            out.write(new byte[0]);
            out.closeEntry();

            out.putNextEntry(new JarEntry("package-info.class"));
            out.write(new byte[0]);
            out.closeEntry();
        }

        // Also check a directory root containing a duplicate class and a folder ending in .class.
        Path folder = Files.createDirectories(dir.resolve("classes"));
        Path classFile = folder.resolve(entryName);
        Files.createDirectories(classFile.getParent());
        Files.write(classFile, bytes);
        Files.createDirectories(folder.resolve("NotAClass.class"));

        SkippedClasses skipped = new SkippedClasses();
        try (ClassResolver.Resolved resolved = ClassResolver.open(
                List.of(jar, folder), List.of(), name -> true, skipped)) {
            assertEquals(1, resolved.classes().size());
            assertEquals(CustomerName.class.getName(), resolved.classes().get(0).getName());
        }
        assertTrue(skipped.warnings().stream().anyMatch(w -> w.contains("found more than once")));
    }

    @Test
    void rejectsCorruptJarWithReadableMessage() throws IOException {
        Path broken = Files.writeString(dir.resolve("broken.jar"), "not a zip");
        IOException error = assertThrows(IOException.class,
                () -> ClassResolver.resolve(List.of(broken), List.of(), name -> true,
                        new SkippedClasses()));
        assertTrue(error.getMessage().contains("not a readable JAR"));
    }
}
