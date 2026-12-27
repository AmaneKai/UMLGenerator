package umlgen;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import lombok.experimental.*;

import umlgen.extract.*;
import umlgen.model.*;
import umlgen.typst.*;

@UtilityClass
public class Main {
    private static final int EXIT_FAILED = 1;
    private static final int EXIT_WRONG_USAGE = 2;

    public static void main(String[] args) {
        Options options;
        try {
            options = Options.parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage() + "\n\n" + Options.USAGE);
            System.exit(EXIT_WRONG_USAGE);
            return;
        }

        try {
            run(options);
        } catch (IOException e) {
            fail(e);
        } catch (UncheckedIOException e) {
            fail(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("error: interrupted");
            System.exit(EXIT_FAILED);
        }
    }

    private static void fail(IOException problem) {
        System.err.println("error: " + explain(problem));
        System.exit(EXIT_FAILED);
    }

    /** Some problems with files only have the path as their message. */
    static String explain(IOException problem) {
        if (problem instanceof AccessDeniedException)
            return "no permission to use " + problem.getMessage();
        if (problem instanceof FileAlreadyExistsException)
            return problem.getMessage() + " is a file, not a folder";
        if (problem instanceof NoSuchFileException)
            return "not found: " + problem.getMessage();

        return problem.getMessage();
    }

    static void run(Options options) throws IOException, InterruptedException {
        if (options.isShowHelp()) {
            System.out.print(Options.USAGE);
            return;
        }

        List<Path> roots = new ArrayList<>();
        for (Path given : options.getRoots())
            roots.addAll(CompiledClasses.locate(given));

        SkippedClasses skipped = new SkippedClasses();
        ClassDiagram diagram;
        try (ClassResolver.Resolved found = ClassResolver.open(roots, options.getLibraries(),
                options::includes, skipped)) {
            diagram = ModelExtractor.extract(found.classes(), skipped);
        }
        skipped.warnings().forEach(warning -> System.err.println("warning: " + warning));
        if (diagram.classes().isEmpty())
            throw new IOException(nothingFound(options));

        ClassDiagram shown = diagram.showing(options.getDependencies());
        if (options.isHideMethods())
            shown = shown.withoutMethods();

        Path out = options.getOut();
        if (out.getParent() != null)
            Files.createDirectories(out.getParent());

        Files.writeString(options.source(), TypstFormatter.format(shown, options.getTheme()));
        if (!options.isTypstOnly())
            TypstCompiler.compile(options.source(), out);

        System.out.println(out + ": " + shown.classes().size() + " classes, "
                + shown.relations().size() + " relationships");
    }

    private static String nothingFound(Options options) {
        String message = "no classes found in " + options.getRoots();
        return options.getPackages().isEmpty() ? message
                : message + " for packages " + options.getPackages();
    }
}
