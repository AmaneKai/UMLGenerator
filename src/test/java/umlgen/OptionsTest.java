package umlgen;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

import umlgen.model.*;
import umlgen.typst.*;

class OptionsTest {
    @TempDir
    private Path dir;

    @Test
    void parsesAllFlags() {
        Options options = Options.parse(new String[]{
                "--out", dir.resolve("diagram.typ").toString(),
                "--dependencies", "none",
                "--package", "model, service,",
                "--hide-methods",
                "--dark",
                dir.toString()
        });

        assertTrue(options.isTypstOnly());
        assertEquals(dir.resolve("diagram.typ"), options.source());
        assertEquals(Dependencies.NONE, options.getDependencies());
        assertEquals(Theme.DARK, options.getTheme());
        assertTrue(options.isHideMethods());
        assertTrue(options.includes("com.shop.model.Order"));
        assertTrue(options.includes("com.shop.service.Checkout"));
        assertFalse(options.includes("com.shop.ui.View"));
        assertFalse(options.includes("DefaultPackageClass"));
    }

    @Test
    void rejectsUppercaseExtensions() {
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--out", dir.resolve("x.TYP").toString(),
                        dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--out", dir.resolve("x.PDF").toString(),
                        dir.toString()}));
    }

    @Test
    void supportsHelpWithoutRoots() {
        Options options = Options.parse(new String[]{"--help"});
        assertTrue(options.isShowHelp());
    }

    @Test
    void rejectsInvalidFlagsExtensionsAndBlankPackages() {
        assertThrows(IllegalArgumentException.class, () -> Options.parse(new String[]{}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--unknown", dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--out"}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--dependencies", "bad", dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--package", " , ", dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--out", ".pdf", dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--out", "uml.txt", dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{"--out", "/", dir.toString()}));
        assertThrows(IllegalArgumentException.class,
                () -> Options.parse(new String[]{dir.resolve("missing").toString()}));
    }
}
