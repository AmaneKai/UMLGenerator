package umlgen.typst;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;

import lombok.*;
import lombok.experimental.*;

/** Turns a Typst document into a PDF, SVG or PNG with the Typst command line tool. */
@UtilityClass
public class TypstCompiler {
    public static void compile(@NonNull Path source, @NonNull Path out)
            throws IOException, InterruptedException {
        Path fonts = Files.createTempDirectory("umlgen-fonts");
        Throwable failure = null;
        try {
            DiagramFont.copyTo(fonts);
            Process process = start(source, out, fonts);
            try {
                process.getOutputStream().close();
                String output = new String(process.getInputStream().readAllBytes(),
                        StandardCharsets.UTF_8).strip();
                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    String details = output.isEmpty() ? "" : ": " + output;
                    throw new IOException("typst could not compile " + source
                            + " (exit code " + exitCode + ")" + details);
                }
                if (!output.isEmpty())
                    System.err.println(output);
            } catch (InterruptedException e) {
                process.destroyForcibly();
                throw e;
            }
        } catch (Throwable e) {
            failure = e;
            throw e;
        } finally {
            try {
                delete(fonts);
            } catch (IOException cleanup) {
                if (failure != null)
                    failure.addSuppressed(cleanup);
                else
                    throw cleanup;
            }
        }
    }

    private static Process start(Path source, Path out, Path fonts) throws IOException {
        try {
            return new ProcessBuilder("typst", "compile", "--font-path",
                    fonts.toAbsolutePath().toString(), "--",
                    source.toAbsolutePath().toString(), out.toAbsolutePath().toString())
                    .redirectErrorStream(true)
                    .start();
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
