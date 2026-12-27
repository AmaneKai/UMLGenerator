package umlgen;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.file.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

import umlgen.sample.*;

class MainTest {
    @TempDir
    private Path dir;

    @Test
    void runsEndToEndForTypstOutput() throws Exception {
        Path classes = Path.of(Account.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
        Path out = dir.resolve("nested/sample.typ");

        Main.run(Options.parse(new String[]{
                "--out", out.toString(),
                "--package", "sample",
                "--hide-methods",
                "--dark",
                classes.toString()
        }));

        String typst = Files.readString(out);
        assertTrue(typst.contains("Account"));
        assertFalse(typst.contains("getCount()"));
    }

    @Test
    void failsWhenNoClassesMatch() throws IOException {
        Path empty = Files.createDirectories(dir.resolve("empty"));
        Options options = Options.parse(new String[]{
                "--out", dir.resolve("out.typ").toString(),
                empty.toString()
        });
        assertThrows(IOException.class, () -> Main.run(options));
    }

    @Test
    void explainsCommonFileExceptions() {
        assertEquals("no permission to use /secret",
                Main.explain(new AccessDeniedException("/secret")));
        assertEquals("/a is a file, not a folder",
                Main.explain(new FileAlreadyExistsException("/a")));
        assertEquals("not found: /missing",
                Main.explain(new NoSuchFileException("/missing")));
    }
}
