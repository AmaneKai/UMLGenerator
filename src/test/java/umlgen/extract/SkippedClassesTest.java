package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

class SkippedClassesTest {
    private final SkippedClasses skipped = new SkippedClasses();

    @Test
    void isSilentWithoutProblems() {
        assertEquals(List.of(), skipped.warnings());
    }

    @Test
    void explainsAllMissingLibrariesAtOnce() {
        for (int i = 0; i < 100; i++)
            skipped.add("View" + i, new NoClassDefFoundError("javafx/fxml/Initializable"));

        assertEquals(1, skipped.warnings().size());
        String warning = skipped.warnings().get(0);
        assertTrue(warning.contains("and 95 more"));
        assertTrue(warning.contains("javafx.fxml"));
        assertTrue(warning.contains("--classpath"));
    }

    @Test
    void doesNotBlameLibrariesForBrokenClasses() {
        skipped.add("Broken", new ClassFormatError("Truncated class file"));
        assertFalse(skipped.warnings().get(0).contains("--classpath"));
    }

    @Test
    void cleansJvmDescriptorsAndBlankMessages() {
        skipped.add("A", new NoClassDefFoundError("Lcom/example/Missing;"));
        skipped.add("B", new NoClassDefFoundError("[Lcom/example/Other;"));
        skipped.add("C", new NoClassDefFoundError(""));
        List<String> warnings = skipped.warnings();
        assertTrue(warnings.get(0).contains("com.example"));
        assertFalse(warnings.get(0).contains("["));
        assertFalse(warnings.get(0).contains(";"));
        assertTrue(warnings.stream().anyMatch(w -> w.contains("skipped C")));
    }
}
