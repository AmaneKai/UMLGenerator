package umlgen.extract;

import java.io.*;
import java.util.*;
import java.util.stream.*;

/** Collects the classes that could not be read, to explain them together instead of one by one. */
public class SkippedClasses {
    private static final int MOST_SHOWN = 5;

    private final Set<String> needingLibraries = new TreeSet<>();
    private final Set<String> missingPackages = new TreeSet<>();
    private final Map<String, String> otherReasons = new TreeMap<>();

    void add(String className, Throwable reason) {
        Optional<String> missing = missingClass(reason);
        if (missing.isEmpty()) {
            otherReasons.put(className, reason.toString());
            return;
        }

        needingLibraries.add(className);
        String name = missing.get();
        missingPackages.add(name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
    }

    void addRepeated(String className) {
        otherReasons.putIfAbsent(className, "found more than once, only the first is shown");
    }

    /** One line for each kind of problem, or none if nothing was skipped. */
    public List<String> warnings() {
        List<String> warnings = new ArrayList<>();
        if (!needingLibraries.isEmpty()) {
            warnings.add("skipped " + shortened(needingLibraries)
                    + ", because of missing libraries: " + shortened(missingPackages)
                    + ". Give their JARs with --classpath, separated by '"
                    + File.pathSeparator + "'.");
        }
        otherReasons.entrySet().stream().limit(MOST_SHOWN)
                .forEach(skipped -> warnings.add("skipped " + skipped.getKey() + " ("
                        + skipped.getValue() + ")"));
        if (otherReasons.size() > MOST_SHOWN)
            warnings.add("skipped " + (otherReasons.size() - MOST_SHOWN) + " more like these");

        return warnings;
    }

    private static String shortened(Set<String> names) {
        String shown = names.stream().limit(MOST_SHOWN).collect(Collectors.joining(", "));
        int left = names.size() - MOST_SHOWN;
        return left > 0 ? shown + " and " + left + " more" : shown;
    }

    private static Optional<String> missingClass(Throwable reason) {
        if (reason instanceof TypeNotPresentException missing)
            return Optional.of(missing.typeName());

        String message = reason.getMessage();
        // With more than a name, the class was found but is broken or in the wrong folder.
        boolean isMissing = reason instanceof NoClassDefFoundError && message != null
                && !message.isBlank() && !message.contains(" ");
        if (!isMissing)
            return Optional.empty();

        String cleaned = message;
        while (cleaned.startsWith("["))
            cleaned = cleaned.substring(1);
        if (cleaned.startsWith("L") && cleaned.endsWith(";") && cleaned.length() > 2)
            cleaned = cleaned.substring(1, cleaned.length() - 1);
        return Optional.of(cleaned.replace('/', '.'));
    }
}
