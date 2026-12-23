package umlgen.typst;

import java.io.*;
import java.nio.file.*;

import lombok.experimental.*;

/** Turns a Typst document into a PDF, SVG or PNG with the Typst command line tool. */
@UtilityClass
public class TypstCompiler {
    public static void compile(Path source, Path out) throws IOException, InterruptedException {
        Path fonts = Files.createTempDirectory("umlgen-fonts");
        try {
            DiagramFont.copyTo(fonts);
            if (start(source, out, fonts).waitFor() != 0)
                throw new IOException("typst could not compile " + source);
        } finally {
            delete(fonts);
        }
    }

    private static Process start(Path source, Path out, Path fonts) throws IOException {
        try {
            return new ProcessBuilder("typst", "compile", "--font-path", fonts.toString(),
                    source.toString(), out.toString()).inheritIO().start();
        } catch (IOException e) {
            throw new IOException("could not run typst, is it installed? "
                    + source + " was written.", e);
        }
    }

    private static void delete(Path directory) throws IOException {
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory)) {
            for (Path file : files) Files.delete(file);
        }
        Files.delete(directory);
    }
}
