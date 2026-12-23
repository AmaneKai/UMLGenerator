package umlgen;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import lombok.*;

import umlgen.layout.*;
import umlgen.model.*;
import umlgen.typst.*;

/** What the user asked for on the command line. */
@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
class Options {
    static final String USAGE = """
            Usage: umlgen [--out FILE] [--classpath PATHS] [--dependencies key|all|none]
                          [--package NAMES] [--hide-methods] [--dark]
                          [--layout auto|layered|magnetic|no-crossings] <project>...

              <project>          a compiled Gradle or Maven project folder, or a class directory
                                 or JAR
              --out FILE         .pdf, .svg, .png or .typ (default: uml.pdf)
                                 The .typ source is always written next to it.
              --classpath PATHS  libraries the classes need, separated by '%s'
              --dependencies     dashed arrows to classes only used in methods (default: key)
                                 key leaves out those that other arrows already imply
              --package NAMES    only draw these packages, separated by ',', such as model,service
              --hide-methods     only draw fields
              --layout           layered follows the arrows, magnetic groups related classes
                                 (default: auto, which picks the better one)
                                 no-crossings writes lines that would cross inside the class,
                                 and takes a few minutes for big projects
              --dark             light lines and text on a dark page
            """.formatted(File.pathSeparator);

    private static final Set<String> EXTENSIONS = Set.of("typ", "pdf", "svg", "png");

    private final List<Path> roots = new ArrayList<>();
    private final List<Path> libraries = new ArrayList<>();
    /** Empty for all packages. */
    private final List<String> packages = new ArrayList<>();
    private Path out = Path.of("uml.pdf");
    private Dependencies dependencies = Dependencies.KEY;
    private LayoutStyle layoutStyle = LayoutStyle.AUTO;
    private Theme theme = Theme.LIGHT;
    private boolean hideMethods = false;
    private boolean showHelp = false;

    static Options parse(String[] args) {
        Options options = new Options();
        Iterator<String> remaining = List.of(args).iterator();
        while (remaining.hasNext() && !options.showHelp) {
            options.read(remaining.next(), remaining);
        }
        if (!options.showHelp)
            options.check();

        return options;
    }

    private void read(String argument, Iterator<String> remaining) {
        switch (argument) {
            case "-h", "--help" -> showHelp = true;
            case "--dependencies" -> dependencies = parseDependencies(value(argument, remaining));
            case "--package" -> packages.addAll(List.of(value(argument, remaining).split(",")));
            case "--layout" -> layoutStyle = parseLayoutStyle(value(argument, remaining));
            case "--hide-methods" -> hideMethods = true;
            case "--dark" -> theme = Theme.DARK;
            case "--out" -> out = Path.of(value(argument, remaining));
            case "--classpath" -> Arrays.stream(value(argument, remaining)
                                        .split(File.pathSeparator))
                                        .filter(path -> !path.isEmpty())
                                        .map(Path::of)
                                        .forEach(libraries::add);
            default -> {
                if (argument.startsWith("-"))
                    throw new IllegalArgumentException("unknown option " + argument);

                roots.add(Path.of(argument));
            }
        }
    }

    private static String value(String option, Iterator<String> remaining) {
        if (!remaining.hasNext())
            throw new IllegalArgumentException(option + " needs a value");

        return remaining.next();
    }

    private static Dependencies parseDependencies(String value) {
        return switch (value) {
            case "key" -> Dependencies.KEY;
            case "all" -> Dependencies.ALL;
            case "none" -> Dependencies.NONE;
            default -> throw new IllegalArgumentException(
                    "--dependencies must be key, all or none");
        };
    }

    private static LayoutStyle parseLayoutStyle(String value) {
        return switch (value) {
            case "auto" -> LayoutStyle.AUTO;
            case "layered" -> LayoutStyle.LAYERED;
            case "magnetic" -> LayoutStyle.MAGNETIC;
            case "no-crossings" -> LayoutStyle.NO_CROSSINGS;
            default -> throw new IllegalArgumentException(
                    "--layout must be auto, layered, magnetic or no-crossings");
        };
    }

    private void check() {
        if (roots.isEmpty())
            throw new IllegalArgumentException("nothing to scan");

        for (Path root : roots) {
            if (!Files.exists(root))
                throw new IllegalArgumentException("not found: " + root);
        }

        boolean hasName = fileName().lastIndexOf('.') > 0;
        if (!hasName || !EXTENSIONS.contains(extension()))
            throw new IllegalArgumentException("--out must end in .pdf, .svg, .png or .typ");
    }

    /** Where the Typst document goes. The same as the output if that is a Typst document. */
    Path source() {
        String name = fileName().substring(0, fileName().lastIndexOf('.'));
        return out.resolveSibling(name + ".typ");
    }

    boolean isTypstOnly() {
        return extension().equals("typ");
    }

    /** Accepts part of a package name, so "model" matches com.shop.model and its subpackages. */
    boolean includes(Class<?> candidate) {
        String packageName = "." + candidate.getPackageName() + ".";
        return packages.isEmpty() || packages.stream()
                .anyMatch(name -> packageName.contains("." + name.strip() + "."));
    }

    private String extension() {
        return fileName().substring(fileName().lastIndexOf('.') + 1);
    }

    private String fileName() {
        // A path such as "/" has no file name.
        return Objects.toString(out.getFileName(), "");
    }
}
