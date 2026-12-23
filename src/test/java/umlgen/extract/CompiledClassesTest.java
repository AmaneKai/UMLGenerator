package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

class CompiledClassesTest {
    @TempDir
    private Path project;

    @Test
    void findsAllGradleModulesButNoTests() throws IOException {
        file("settings.gradle.kts");
        Path app = folder("app/build/classes/java/main");
        Path kotlin = folder("app/build/classes/kotlin/main");
        Path core = folder("libs/core/build/classes/java/main");
        folder("app/build/classes/java/test");
        folder("buildSrc/build/classes/java/main");
        assertEquals(List.of(app, kotlin, core), CompiledClasses.locate(project));
    }

    @Test
    void onlyUsesTheBuildToolOfTheProject() throws IOException {
        Path gradle = folder("build/classes/java/main");
        Path maven = folder("target/classes");
        file("pom.xml");
        assertEquals(List.of(maven), CompiledClasses.locate(project));
        file("build.gradle");
        assertEquals(List.of(gradle), CompiledClasses.locate(project));
    }

    @Test
    void tellsHowToCompile() throws IOException {
        file("pom.xml");
        assertTrue(messageFor(project).contains("mvn compile"));
        file("build.gradle");
        assertTrue(messageFor(project).contains("gradle classes"));
        file("gradlew");
        assertTrue(messageFor(project).contains("./gradlew classes"));
    }

    @Test
    void keepsClassDirectoriesAndJars() throws IOException {
        Path classes = folder("com/shop").getParent().getParent();
        assertEquals(List.of(classes), CompiledClasses.locate(classes));
        Path jar = file("shop.jar");
        assertEquals(List.of(jar), CompiledClasses.locate(jar));
    }

    private static String messageFor(Path project) {
        return assertThrows(IOException.class, () -> CompiledClasses.locate(project)).getMessage();
    }

    private Path folder(String path) throws IOException {
        return Files.createDirectories(project.resolve(path));
    }

    private Path file(String name) throws IOException {
        return Files.createFile(project.resolve(name));
    }
}
